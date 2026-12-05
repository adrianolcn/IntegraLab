ALTER TABLE mission_options ADD COLUMN label_en VARCHAR(255);
ALTER TABLE simulation_nodes ADD COLUMN label_en VARCHAR(255);
ALTER TABLE simulation_nodes ADD COLUMN description_en TEXT;

INSERT INTO missions (
    id, module_id, title, title_en, slug, description, description_en, objective, objective_en,
    difficulty, xp_reward, order_index, mission_type, expected_answer, success_feedback,
    error_feedback, validation_strategy
)
VALUES
(
    '33333333-3333-3333-3333-000000000009',
    (SELECT id FROM learning_modules WHERE slug = 'o-que-e-uma-api'),
    'Identifique o papel da API', 'Identify the API role', 'identifique-papel-api',
    'A loja online precisa consultar o catálogo sem acessar diretamente o banco de dados.',
    'The online store needs to query the catalog without accessing the database directly.',
    'Escolha o componente que recebe a requisição do cliente, aplica as regras e conversa com o banco.',
    'Choose the component that receives the client request, applies rules, and talks to the database.',
    'BEGINNER', 60, 1, 'MULTIPLE_CHOICE', 'api_service',
    'Isso mesmo. A API oferece um contrato para o cliente pedir dados sem depender dos detalhes internos do banco.',
    'Revise o caminho da requisição: o cliente conversa com a API, e a API coordena o acesso aos dados.',
    'MULTIPLE_CHOICE_OPTION'
),
(
    '33333333-3333-3333-3333-000000000010',
    (SELECT id FROM learning_modules WHERE slug = 'request-e-response'),
    'Reconheça o início do ciclo HTTP', 'Recognize the start of the HTTP cycle', 'reconheca-inicio-ciclo-http',
    'Um cliente consulta a API para listar os produtos disponíveis.',
    'A client queries the API to list the available products.',
    'Escolha a mensagem que o cliente envia primeiro para iniciar a comunicação HTTP.',
    'Choose the message the client sends first to start HTTP communication.',
    'BEGINNER', 60, 1, 'MULTIPLE_CHOICE', 'request',
    'Correto. O cliente inicia o ciclo enviando uma requisição; a resposta vem depois do processamento.',
    'Observe quem inicia a conversa: o servidor aguarda uma requisição do cliente antes de responder.',
    'MULTIPLE_CHOICE_OPTION'
);

INSERT INTO mission_options (mission_id, label, label_en, value, explanation, explanation_en, correct, order_index)
VALUES
('33333333-3333-3333-3333-000000000009', 'Serviço de API', 'API service', 'api_service',
 'A API recebe a requisição e aplica o contrato de comunicação.',
 'The API receives the request and applies the communication contract.', true, 1),
('33333333-3333-3333-3333-000000000009', 'Banco de dados', 'Database', 'database',
 'O banco guarda os dados, mas não é a interface de comunicação usada pelo cliente.',
 'The database stores data, but it is not the communication interface used by the client.', false, 2),
('33333333-3333-3333-3333-000000000009', 'Aplicativo cliente', 'Client application', 'client',
 'O cliente inicia a chamada; ele não substitui o serviço da API.',
 'The client starts the call; it does not replace the API service.', false, 3),
('33333333-3333-3333-3333-000000000009', 'Tela da loja', 'Store page', 'web_page',
 'A tela apresenta informações, mas a comunicação com os dados acontece pela API.',
 'The page presents information, but communication with the data happens through the API.', false, 4),
('33333333-3333-3333-3333-000000000010', 'Request (requisição)', 'Request', 'request',
 'A requisição é a mensagem enviada pelo cliente para pedir uma operação.',
 'The request is the message sent by the client to ask for an operation.', true, 1),
('33333333-3333-3333-3333-000000000010', 'Response (resposta)', 'Response', 'response',
 'A resposta é enviada pelo servidor depois que a requisição é processada.',
 'The response is sent by the server after the request is processed.', false, 2),
('33333333-3333-3333-3333-000000000010', 'Consulta ao banco', 'Database query', 'database_query',
 'A consulta ao banco é uma etapa interna do servidor, não a mensagem inicial do cliente.',
 'The database query is an internal server step, not the client’s initial message.', false, 3),
('33333333-3333-3333-3333-000000000010', 'Renderização da tela', 'Page render', 'page_render',
 'A tela é atualizada pelo cliente depois da resposta; ela não inicia o ciclo HTTP.',
 'The client updates the page after the response; it does not start the HTTP cycle.', false, 4);

UPDATE theory_lessons
SET related_mission_id = '33333333-3333-3333-3333-000000000009',
    before_mission = 'Na missão a seguir, identifique qual componente recebe o pedido do cliente e coordena o acesso aos dados.',
    before_mission_en = 'In the next mission, identify which component receives the client request and coordinates access to data.'
WHERE module_id = (SELECT id FROM learning_modules WHERE slug = 'o-que-e-uma-api');

UPDATE theory_lessons
SET related_mission_id = '33333333-3333-3333-3333-000000000010',
    before_mission = 'Na missão a seguir, acompanhe a troca entre cliente e servidor e identifique qual mensagem inicia o ciclo.',
    before_mission_en = 'In the next mission, follow the exchange between client and server and identify which message starts the cycle.'
WHERE module_id = (SELECT id FROM learning_modules WHERE slug = 'request-e-response');

INSERT INTO guided_steps (
    mission_id, title, content, step_type, order_index, example, common_mistake,
    checkpoint_question, checkpoint_answer, explanation, title_en, content_en,
    example_en, common_mistake_en, checkpoint_question_en, explanation_en
)
VALUES
(
    '33333333-3333-3333-3333-000000000009',
    'Separe as responsabilidades',
    'O cliente inicia a chamada. A API valida o pedido e coordena a regra de negócio. O banco persiste os dados.',
    'CONCEPT', 1,
    'App da loja → API de catálogo → banco de produtos',
    'Tratar a API e o banco de dados como se fossem o mesmo componente.',
    'Qual componente oferece o contrato usado pelo cliente?', 'api',
    'A API é a interface de comunicação. O banco é um detalhe interno de armazenamento.',
    'Separate the responsibilities',
    'The client starts the call. The API validates the request and coordinates business rules. The database persists data.',
    'Store app → catalog API → product database',
    'Treating the API and database as if they were the same component.',
    'Which component provides the contract used by the client?',
    'The API is the communication interface. The database is an internal storage detail.'
),
(
    '33333333-3333-3333-3333-000000000010',
    'Siga a ordem das mensagens',
    'O cliente envia uma Request com método e caminho. O servidor processa e devolve uma Response com status e dados.',
    'FLOW', 1,
    'Cliente: GET /products → Servidor: 200 OK + lista de produtos',
    'Esperar que o servidor envie uma Response antes de receber uma Request.',
    'Qual mensagem o cliente envia para iniciar o ciclo?', 'request',
    'No modelo HTTP tradicional, o servidor aguarda a requisição do cliente para então responder.',
    'Follow the message order',
    'The client sends a request with a method and path. The server processes it and returns a response with a status and data.',
    'Client: GET /products → Server: 200 OK + product list',
    'Expecting the server to send a response before receiving a request.',
    'Which message does the client send to start the cycle?',
    'In the traditional HTTP model, the server waits for the client request before replying.'
);

INSERT INTO mission_scenarios (
    mission_id, title, description, initial_request_json, simulated_response_json, explanation,
    title_en, description_en, explanation_en
)
VALUES
(
    '33333333-3333-3333-3333-000000000009',
    'Uma consulta ao catálogo',
    'O aplicativo precisa buscar produtos sem conhecer como o banco os armazena.',
    '{"method":"GET","path":"/products","headers":{"Accept":"application/json"},"body":null}',
    '{"status":200,"body":{"products":[{"id":1,"name":"Teclado"}]}}',
    'A API recebe a chamada do cliente, aplica suas regras e responde com os dados permitidos.',
    'A catalog lookup',
    'The app needs to fetch products without knowing how the database stores them.',
    'The API receives the client call, applies its rules, and responds with the allowed data.'
),
(
    '33333333-3333-3333-3333-000000000010',
    'A primeira mensagem',
    'Acompanhe a troca de mensagens quando o cliente consulta o catálogo.',
    '{"method":"GET","path":"/products","headers":{"Accept":"application/json"},"body":null}',
    '{"status":200,"body":{"products":[{"id":1,"name":"Teclado"}]}}',
    'A Request inicia a conversa; a Response traz o resultado do processamento.',
    'The first message',
    'Follow the message exchange when the client queries the catalog.',
    'The request starts the conversation; the response carries the processing result.'
);

INSERT INTO simulation_nodes (scenario_id, node_key, label, label_en, node_type, description, description_en, position_x, position_y)
SELECT s.id, 'client', 'Aplicativo', 'Store app', 'CLIENT', 'Inicia a consulta ao catálogo.', 'Starts the catalog lookup.', 0, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';
INSERT INTO simulation_nodes (scenario_id, node_key, label, label_en, node_type, description, description_en, position_x, position_y)
SELECT s.id, 'api', 'API de catálogo', 'Catalog API', 'SERVICE', 'Valida o pedido e consulta os dados.', 'Validates the request and queries the data.', 360, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';
INSERT INTO simulation_nodes (scenario_id, node_key, label, label_en, node_type, description, description_en, position_x, position_y)
SELECT s.id, 'database', 'Banco', 'Database', 'DATABASE', 'Armazena os produtos.', 'Stores the products.', 720, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';

INSERT INTO simulation_nodes (scenario_id, node_key, label, label_en, node_type, description, description_en, position_x, position_y)
SELECT s.id, 'client', 'Cliente', 'Client', 'CLIENT', 'Envia a primeira mensagem.', 'Sends the first message.', 0, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000010';
INSERT INTO simulation_nodes (scenario_id, node_key, label, label_en, node_type, description, description_en, position_x, position_y)
SELECT s.id, 'api', 'Servidor da API', 'API server', 'SERVICE', 'Processa e responde à requisição.', 'Processes and responds to the request.', 360, 0
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000010';

INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'client', 'api', 'REQUEST', 'SUCCESS', 'GET', '/products', 200, 'O cliente pede os produtos pela API.', s.initial_request_json, NULL, 1
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'api', 'database', 'QUERY', 'SUCCESS', NULL, NULL, NULL, 'A API consulta o armazenamento interno.', NULL, NULL, 2
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'api', 'client', 'RESPONSE', 'SUCCESS', NULL, NULL, 200, 'A API devolve a lista de produtos.', NULL, s.simulated_response_json, 3
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000009';

INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'client', 'api', 'REQUEST', 'SUCCESS', 'GET', '/products', 200, 'A Request sai do cliente e inicia o ciclo.', s.initial_request_json, NULL, 1
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000010';
INSERT INTO simulation_steps (scenario_id, from_node_key, to_node_key, step_type, status, method, path, status_code, log_message, payload_example, response_example, order_index)
SELECT s.id, 'api', 'client', 'RESPONSE', 'SUCCESS', NULL, NULL, 200, 'A Response retorna depois do processamento.', NULL, s.simulated_response_json, 2
FROM mission_scenarios s WHERE s.mission_id = '33333333-3333-3333-3333-000000000010';
