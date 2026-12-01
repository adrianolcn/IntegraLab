ALTER TABLE missions ADD COLUMN ideal_answer TEXT;
ALTER TABLE missions ADD COLUMN ideal_answer_en TEXT;

INSERT INTO missions (
    id, module_id, title, slug, description, objective, difficulty, xp_reward,
    order_index, mission_type, expected_answer, accepted_answers, success_feedback, error_feedback,
    validation_strategy, title_en, description_en, objective_en, ideal_answer, ideal_answer_en
) VALUES
(
    '33333333-3333-3333-3333-000000000007',
    '22222222-2222-2222-2222-000000000004',
    'Monte um payload JSON válido',
    'validar-json-path-requisicao',
    'Monte a requisição de criação e confirme que o campo obrigatório está no body.',
    'Envie o JSON completo de uma requisição POST para /products com Content-Type application/json e body.name igual a Produto Demo.',
    'BEGINNER', 90, 1, 'TEXT_ANSWER', '$.body.name=Produto Demo', '$.body.name=Demo Product',
    'O JSONPath encontrou o nome esperado no body da requisição.',
    'Revise a estrutura da requisição e confirme que body.name contém Produto Demo.',
    'JSON_PATH_EQUALS',
    'Build a valid JSON payload',
    'Build the creation request and confirm the required field is in its body.',
    'Submit the full JSON for a POST request to /products with Content-Type application/json and body.name set to Demo Product.',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Produto Demo"}}',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo Product"}}'
),
(
    '33333333-3333-3333-3333-000000000008',
    '22222222-2222-2222-2222-000000000004',
    'Configure o header Content-Type',
    'validar-header-content-type',
    'Corrija os metadados da requisição para declarar que o body está em JSON.',
    'Envie o JSON completo de uma requisição POST para /products com o header Content-Type igual a application/json.',
    'BEGINNER', 90, 2, 'TEXT_ANSWER', 'Content-Type=application/json', NULL,
    'O header Content-Type informa corretamente que o payload está em JSON.',
    'Confira o nome do header e o valor application/json.',
    'HEADER_EQUALS',
    'Set the Content-Type header',
    'Fix the request metadata to declare that its body is JSON.',
    'Submit the full JSON for a POST request to /products with the Content-Type header set to application/json.',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Produto Demo"}}',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo Product"}}'
);

INSERT INTO guided_steps (mission_id, title, content, step_type, order_index, example, common_mistake, title_en, content_en)
VALUES
(
    '33333333-3333-3333-3333-000000000007',
    'Body da requisição',
    'O body carrega os dados do recurso. Nesta missão, o JSONPath $.body.name verifica o campo name dentro do objeto body.',
    'CONCEPT', 1,
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Produto Demo"}}',
    'Enviar name na raiz do JSON em vez de dentro de body.',
    'Request body',
    'The body carries resource data. This mission checks the name field inside the body object with the JSONPath $.body.name.'
),
(
    '33333333-3333-3333-3333-000000000008',
    'Header Content-Type',
    'Headers descrevem os metadados da requisição. Content-Type: application/json informa o formato do body enviado.',
    'CONCEPT', 1,
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Produto Demo"}}',
    'Usar o nome do header com grafia diferente não é um problema; omitir o header ou enviar outro formato é.',
    'Content-Type header',
    'Headers describe request metadata. Content-Type: application/json declares the format of the body being sent.'
);

INSERT INTO mission_scenarios (
    mission_id, title, description, initial_request_json, simulated_response_json, explanation,
    title_en, description_en, explanation_en
)
VALUES
(
    '33333333-3333-3333-3333-000000000007',
    'Confira o payload',
    'A API recebeu o método e o formato corretos, mas não encontrou o campo name obrigatório no body.',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"description":"Mouse sem fio"}}',
    '{"status":422,"error":"Campo obrigatório name ausente"}',
    'O validador percorre o JSON da requisição e compara o valor encontrado no JSONPath configurado.',
    'Inspect the payload',
    'The API received the correct method and media type but did not find the required name field in the body.',
    'The validator traverses request JSON and compares the value at the configured JSONPath.'
),
(
    '33333333-3333-3333-3333-000000000008',
    'Confira os metadados',
    'O body está presente, mas o servidor não sabe interpretá-lo sem o header Content-Type correto.',
    '{"method":"POST","path":"/products","headers":{"Content-Type":"text/plain"},"body":{"name":"Produto Demo"}}',
    '{"status":415,"error":"Unsupported Media Type"}',
    'Nomes de headers não diferenciam maiúsculas de minúsculas; o valor do Content-Type precisa declarar JSON.',
    'Inspect the metadata',
    'The body is present, but the server cannot interpret it without the correct Content-Type header.',
    'Header names are case-insensitive; the Content-Type value must declare JSON.'
);

INSERT INTO simulation_nodes (scenario_id, node_key, label, node_type, description, position_x, position_y)
SELECT s.id, 'client', 'Client', 'CLIENT', 'Builds the HTTP request.', 0, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000007';
INSERT INTO simulation_nodes (scenario_id, node_key, label, node_type, description, position_x, position_y)
SELECT s.id, 'api', 'Products API', 'SERVICE', 'Validates the received payload.', 360, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000007';

INSERT INTO simulation_nodes (scenario_id, node_key, label, node_type, description, position_x, position_y)
SELECT s.id, 'client', 'Client', 'CLIENT', 'Sets the headers and body.', 0, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000008';
INSERT INTO simulation_nodes (scenario_id, node_key, label, node_type, description, position_x, position_y)
SELECT s.id, 'api', 'Products API', 'SERVICE', 'Checks the declared media type.', 360, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000008';

INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'client', 'api', 'REQUEST', 'FAILED', 'POST', '/products', 422, 'O body não contém o campo name.', s.initial_request_json, s.simulated_response_json, 1
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000007';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'api', 'client', 'RESPONSE', 'FAILED', NULL, NULL, 422, 'Campo obrigatório ausente.', NULL, s.simulated_response_json, 2
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000007';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'client', 'api', 'REQUEST', 'FAILED', 'POST', '/products', 415, 'Content-Type não declara JSON.', s.initial_request_json, s.simulated_response_json, 1
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000008';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'api', 'client', 'RESPONSE', 'FAILED', NULL, NULL, 415, 'Formato do body não suportado.', NULL, s.simulated_response_json, 2
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000008';
