-- Completes the English version of the HTTP track and stores line breaks in code examples as real line breaks.

ALTER TABLE missions ADD COLUMN success_feedback_en TEXT;
ALTER TABLE missions ADD COLUMN error_feedback_en TEXT;

UPDATE learning_modules SET title_en = 'Debugging Errors' WHERE slug = 'debug-de-erros';

UPDATE missions AS m SET
    title_en = COALESCE(NULLIF(m.title_en, ''), v.title),
    objective_en = COALESCE(NULLIF(m.objective_en, ''), v.objective),
    success_feedback_en = v.success,
    error_feedback_en = v.error
FROM (VALUES
    ('primeira-requisicao-get', 'Build your first GET request', 'Identify which method to use to fetch data.',
     'Perfect. The GET method fetches information without changing the resource on the server.',
     'Review the HTTP methods. To fetch data, we normally use GET.'),
    ('post-com-json', 'Send a POST request with JSON', 'Identify which method to use to create data.',
     'Correct. POST is used to send data and create a new resource.',
     'When we send data to create something, the most common method is POST.'),
    ('corrija-erro-400', 'Fix a 400 error', 'Identify the problem in an invalid request.',
     'Exactly. A 400 error means the request has a problem, such as a malformed payload or invalid fields.',
     'Look at the request body. The problem is in the data sent by the client.'),
    ('identifique-erro-401', 'Identify a 401 error', 'Diagnose a request that failed authentication.',
     'Correct. A 401 error means authentication failed, usually because the token is missing, invalid or expired.',
     'Look at the Authorization header. The API could not authenticate the request.'),
    ('status-code-criacao', 'Choose the correct status code', 'Identify the code returned when a resource is created successfully.',
     'Well done. The 201 Created status means a resource was created successfully.',
     'When something is created successfully, the most suitable status is usually 201 Created.'),
    ('fluxo-requisicao-autenticada', 'Follow the flow of an authenticated request', 'Which header is used to send the Bearer token?',
     'Perfect. The Authorization header carries the token used to authenticate the request.',
     'Think about the header used to send the Bearer token in an HTTP request.'),
    ('validar-json-path-requisicao', 'Build a valid JSON payload', NULL,
     'The JSONPath found the expected name in the request body.',
     'Review the structure of the request and make sure body.name contains Demo Product.'),
    ('validar-header-content-type', 'Set the Content-Type header', NULL,
     'The Content-Type header correctly declares that the payload is JSON.',
     'Check the header name and the application/json value.'),
    ('identifique-papel-api', 'Identify the API role', NULL,
     'That is right. The API offers a contract so the client can request data without depending on the internal details of the database.',
     'Review the path of the request: the client talks to the API, and the API coordinates access to the data.'),
    ('reconheca-inicio-ciclo-http', 'Recognize the start of the HTTP cycle', NULL,
     'Correct. The client starts the cycle by sending a request; the response comes after processing.',
     'Notice who starts the conversation: the server waits for a client request before responding.')
) AS v(slug, title, objective, success, error)
WHERE m.slug = v.slug;

UPDATE guided_steps AS g SET
    title_en = COALESCE(NULLIF(g.title_en, ''), v.title),
    content_en = COALESCE(NULLIF(g.content_en, ''), v.content),
    example_en = COALESCE(NULLIF(g.example_en, ''), v.example),
    common_mistake_en = COALESCE(NULLIF(g.common_mistake_en, ''), v.mistake)
FROM (VALUES
    ('primeira-requisicao-get', 1, 'Client and server',
     'On the web, the client asks for information and the server answers. HTTP is the language they use to talk.',
     'Browser (client) -> Server',
     'Thinking that the server starts the conversation. In HTTP, the client always begins by sending the request.'),
    ('primeira-requisicao-get', 2, 'GET method',
     'When you only want to read or fetch information without changing anything, you use the GET method.',
     'GET /products',
     'Using GET to try to create data. GET is meant for reading.'),
    ('post-com-json', 1, 'The POST method',
     'To send structured information and save it on the server, we use POST.',
     E'POST /api/users\nContent-Type: application/json',
     'Using GET to try to create new data.'),
    ('post-com-json', 2, 'JSON body',
     'POST expects you to send the payload in the request body, often in JSON format.',
     '{"name": "Alice"}',
     'Forgetting to send the Content-Type: application/json header.'),
    ('corrija-erro-400', 1, 'Client-side errors',
     'When the request is malformed or required data is missing, the server rejects it with a 4xx.',
     'HTTP 400 Bad Request',
     'Thinking that the server is down when the client simply sent invalid data.'),
    ('identifique-erro-401', 1, 'Authentication',
     'To access private resources, the API needs to know who you are.',
     'Missing Authorization header',
     'Confusing 401 Unauthorized (login failure) with 403 Forbidden (permission failure).'),
    ('status-code-criacao', 1, 'HTTP status',
     'The protocol provides the 201 Created status for when the server creates a new entity.',
     'HTTP 201',
     'Returning a generic 200 OK for every success and ignoring 201.'),
    ('fluxo-requisicao-autenticada', 1, 'Authorization header',
     'In the usual REST setup with JWT, the token travels in the header.',
     'Authorization: Bearer <your-token-here>',
     'Sending the token in the URL (query string), which compromises security.'),
    ('validar-json-path-requisicao', 1, 'Request body', NULL,
     '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo Product"}}',
     'Sending name at the root of the JSON instead of inside body.'),
    ('validar-header-content-type', 1, 'Content-Type header', NULL,
     '{"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo Product"}}',
     'Writing the header name with different letter case is not a problem; omitting the header or sending another format is.')
) AS v(slug, order_index, title, content, example, mistake)
JOIN missions AS m ON m.slug = v.slug
WHERE g.mission_id = m.id AND g.order_index = v.order_index;

UPDATE mission_options AS o SET
    label_en = COALESCE(NULLIF(o.label_en, ''), v.label, o.label),
    explanation_en = COALESCE(NULLIF(o.explanation_en, ''), v.explanation)
FROM (VALUES
    ('post-com-json', 'OPTIONS', NULL, 'Incorrect. OPTIONS is a preflight method often used by browsers in CORS requests.'),
    ('corrija-erro-400', 'payload_invalido', 'Invalid payload (400)', 'Exactly. 400 Bad Request means the data sent by the client does not follow the format the server expects.'),
    ('corrija-erro-400', 'token_expirado', 'Expired token (401)', 'Incorrect. Token problems return 401 Unauthorized.'),
    ('corrija-erro-400', 'recurso_nao_encontrado', 'Resource not found (404)', 'Incorrect. A 404 would be returned if the requested URL did not exist on the server.'),
    ('corrija-erro-400', 'servidor_indisponivel', 'Service unavailable (503)', 'Incorrect. A 503 would mean a system failure (backend down). The problem came from the format of the JSON that was sent.'),
    ('identifique-erro-401', 'token_ausente_ou_invalido', 'Missing token (401)', 'Correct. The API blocked access because it could not find or recognize the identity of the request (authentication failure).'),
    ('identifique-erro-401', 'rota_inexistente', 'Route not found (404)', 'Incorrect. The system knows the route exists (probably /dashboard), but the gateway did not let the processing continue.'),
    ('identifique-erro-401', 'payload_invalido', 'Invalid payload (400)', 'Incorrect. A 400 points to an error in the data (such as JSON with missing quotes), but the error that blocks the request earlier is about security.'),
    ('identifique-erro-401', 'erro_interno', 'Internal error (500)', 'Incorrect. Errors in the 500 range would mean the platform failed. The 401 block is a correct defensive action by the API.'),
    ('status-code-criacao', '200', NULL, 'Incorrect. Although it means success, it is too generic. Explicit creation has a better code.'),
    ('status-code-criacao', '201', NULL, 'Perfect. It is the ideal code to say that the POST created a new entity in the system.'),
    ('status-code-criacao', '400', NULL, 'Incorrect. A 400 would mean the creation failed because of inconsistent client data.'),
    ('status-code-criacao', '500', NULL, 'Incorrect. A 500 would mean a service failure or an unhandled exception.'),
    ('fluxo-requisicao-autenticada', 'authorization', NULL, 'Correct. This is the header that carries the Bearer token that unlocks our session in the API.'),
    ('fluxo-requisicao-autenticada', 'content-type', NULL, 'Incorrect. Content-Type declares the format of the data being sent (such as application/json); it does not carry credentials.'),
    ('fluxo-requisicao-autenticada', 'accept', NULL, 'Incorrect. Accept says which response format the client expects, not who the client is.'),
    ('fluxo-requisicao-autenticada', 'cache-control', NULL, 'Incorrect. This header controls the cache rules of the browser or an intermediate proxy.')
) AS v(slug, value, label, explanation)
JOIN missions AS m ON m.slug = v.slug
WHERE o.mission_id = m.id AND o.value = v.value;

UPDATE mission_scenarios AS s SET
    title_en = v.title, description_en = v.description, explanation_en = v.explanation
FROM (VALUES
    ('primeira-requisicao-get', 'Fetching products', 'Simulation of a call that lists the products in the catalog.', 'The complete flow of a simple read request.'),
    ('post-com-json', 'Creating a user', 'Simulation of sending a new record with POST.', 'Success flow for creating a resource.'),
    ('corrija-erro-400', 'Invalid payload', 'The client sends malformed JSON.', 'The server stops the request and tells the client.'),
    ('identifique-erro-401', 'Anonymous attempt', 'The client tries to open a dashboard without a token.', 'The gateway blocks the request immediately.'),
    ('status-code-criacao', 'Record created', 'Success when registering something new.', 'The server confirms the creation and usually returns a Location header.'),
    ('fluxo-requisicao-autenticada', 'Complete JWT flow', 'The client sends the header; the gateway validates it and forwards the request.', 'Security in layers.')
) AS v(slug, title, description, explanation)
JOIN missions AS m ON m.slug = v.slug
WHERE s.mission_id = m.id AND NULLIF(s.title_en, '') IS NULL;

UPDATE simulation_nodes AS n SET label_en = v.label
FROM (VALUES
    ('Navegador', 'Browser'), ('Seu Computador', 'Your computer'), ('Serviço de Usuários', 'User service'),
    ('Validador', 'Validator'), ('Serviço de Produtos', 'Product service'), ('Serviço Interno', 'Internal service')
) AS v(label_pt, label)
WHERE n.label = v.label_pt AND NULLIF(n.label_en, '') IS NULL;

UPDATE simulation_steps AS st SET log_message_en = v.message
FROM (VALUES
    ('Rejeitado por validação', 'Rejected by validation'),
    ('Enviou payload invalido', 'Sent an invalid payload'),
    ('Retorna ao cliente (200)', 'Returns to the client (200)'),
    ('Envia request com Authorization', 'Sends the request with Authorization'),
    ('Retorna usuário', 'Returns the user'),
    ('Token validado, repassando...', 'Token validated, forwarding...'),
    ('Gateway bloqueou a passagem. HTTP 401', 'The gateway blocked the request. HTTP 401'),
    ('Acessando recurso privado sem token', 'Accessing a private resource without a token'),
    ('A API devolve a lista de produtos.', 'The API returns the product list.'),
    ('A API consulta o armazenamento interno.', 'The API queries its internal storage.'),
    ('O cliente pede os produtos pela API.', 'The client requests the products through the API.'),
    ('Servidor processou e retornou 201 Created', 'The server processed it and returned 201 Created'),
    ('Enviando payload JSON com POST', 'Sending a JSON payload with POST'),
    ('Cliente enviou GET request para o Gateway', 'The client sent a GET request to the gateway'),
    ('Gateway repassou para o serviço de produtos', 'The gateway forwarded it to the product service'),
    ('Serviço retornou lista de produtos com status 200', 'The service returned the product list with status 200'),
    ('Gateway devolveu a resposta JSON ao cliente', 'The gateway returned the JSON response to the client'),
    ('A Request sai do cliente e inicia o ciclo.', 'The request leaves the client and starts the cycle.'),
    ('A Response retorna depois do processamento.', 'The response returns after processing.'),
    ('Sucesso 201', 'Success 201'),
    ('Criação', 'Creation'),
    ('Content-Type não declara JSON.', 'Content-Type does not declare JSON.'),
    ('Formato do body não suportado.', 'Unsupported body format.'),
    ('Campo obrigatório ausente.', 'Missing required field.'),
    ('O body não contém o campo name.', 'The body does not contain the name field.')
) AS v(message_pt, message)
WHERE st.log_message = v.message_pt AND NULLIF(st.log_message_en, '') IS NULL;

-- The examples were stored with the two characters "\n" instead of a line break.
UPDATE guided_steps SET example = replace(example, '\n', E'\n') WHERE position('\n' IN example) > 0;
UPDATE theory_lessons SET
    request_example = replace(request_example, '\n', E'\n'),
    request_example_en = replace(request_example_en, '\n', E'\n'),
    response_example = replace(response_example, '\n', E'\n'),
    response_example_en = replace(response_example_en, '\n', E'\n');

-- English lessons still used the Portuguese names of some concepts, in the text and in the glossary.
DO $body$
DECLARE
    term RECORD;
    lesson RECORD;
    items JSONB;
BEGIN
    CREATE TEMP TABLE concept_names (pt TEXT PRIMARY KEY, en TEXT NOT NULL) ON COMMIT DROP;
    INSERT INTO concept_names VALUES
        ('Servidor', 'Server'), ('Cliente', 'Client'), ('Banco de dados', 'Database'),
        ('Autenticação', 'Authentication'), ('Autorização', 'Authorization (permissions)'),
        ('Credenciais', 'Credentials'), ('Sessão', 'Session'), ('Endpoint protegido', 'Protected endpoint'),
        ('Método HTTP', 'HTTP Method'), ('API REST', 'REST API'), ('Idempotência', 'Idempotency'),
        ('Erro do Cliente', 'Client Error'), ('Erro do Servidor', 'Server Error');

    FOR term IN
        SELECT repeat('{', 2) || pt || repeat('}', 2) AS pt_note, repeat('{', 2) || en || repeat('}', 2) AS en_note FROM concept_names
    LOOP
        UPDATE theory_lessons SET
            content_en = replace(content_en, term.pt_note, term.en_note),
            key_concepts_detailed_en = replace(key_concepts_detailed_en, term.pt_note, term.en_note),
            common_mistakes_detailed_en = replace(common_mistakes_detailed_en, term.pt_note, term.en_note),
            interactive_content_en = replace(interactive_content_en, term.pt_note, term.en_note),
            interactive_flow_en = replace(interactive_flow_en, term.pt_note, term.en_note),
            analogy_en = replace(analogy_en, term.pt_note, term.en_note);
    END LOOP;

    FOR lesson IN SELECT id, glossary_en FROM theory_lessons WHERE NULLIF(glossary_en, '') IS NOT NULL LOOP
        -- A lesson may already have the English entry; it wins over the renamed one.
        SELECT jsonb_agg(entry ORDER BY position) INTO items FROM (
            SELECT DISTINCT ON (lower(name)) entry, position FROM (
                SELECT COALESCE(c.en, g.value ->> 'term') AS name,
                       CASE WHEN c.en IS NULL THEN g.value ELSE jsonb_set(g.value, '{term}', to_jsonb(c.en)) END AS entry,
                       g.ordinality AS position,
                       c.en IS NOT NULL AS renamed
                FROM jsonb_array_elements(lesson.glossary_en::jsonb) WITH ORDINALITY AS g
                LEFT JOIN concept_names AS c ON c.pt = g.value ->> 'term'
            ) AS named
            ORDER BY lower(name), renamed, position
        ) AS unique_terms;
        UPDATE theory_lessons SET glossary_en = items::text WHERE id = lesson.id;
    END LOOP;
END
$body$;
