package com.integralab.sandbox;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SandboxHttpService {

    public SandboxHttpResponse processRequest(SandboxHttpRequest request) {
        return processRequest(request, "pt-BR");
    }

    public SandboxHttpResponse processRequest(SandboxHttpRequest request, String language) {
        boolean en = language != null && language.startsWith("en");
        SandboxHttpResponse response = new SandboxHttpResponse();
        List<String> logs = new ArrayList<>();
        List<String> hints = new ArrayList<>();
        
        logs.add(text(en, "Request recebida pelo sandbox.", "Request received by the sandbox."));

        String method = request.getMethod();
        String path = request.getPath();

        if (method == null || path == null) {
            return buildErrorResponse(400, "Bad Request", text(en, "Método e path são obrigatórios.", "Method and path are required."), logs, hints, "INVALID_INPUT", en);
        }
        method = method.toUpperCase();
        
        if (!path.startsWith("/")) {
            return buildErrorResponse(400, "Bad Request", text(en, "O path deve começar com '/'. Não use URLs completas.", "The path must start with '/'. Do not use full URLs."), logs, hints, "INVALID_PATH_FORMAT", en);
        }
        
        logs.add(text(en, "Método " + method + " identificado.", "Method " + method + " identified."));
        logs.add(text(en, "Rota " + path + " encontrada.", "Path " + path + " read."));

        // The query string does not take part in route selection.
        path = path.replaceFirst("\\?.*$", "");

        // Rule 1, 2, 3: GET /products
        if (path.equals("/products") && method.equals("GET")) {
            return buildProductsListResponse(logs, hints, en);
        } else if (path.matches("/products/\\d+") && method.equals("GET")) {
            // Kept as text: the id is typed by the student and may not fit in an int.
            String id = path.substring("/products/".length()).replaceFirst("^0+(?=\\d)", "");
            if (id.equals("1")) {
                return buildProductDetailResponse(logs, hints, en);
            } else {
                return buildErrorResponse(404, "Not Found", text(en, "Produto com ID " + id + " não existe na base de dados simulada.", "Product with ID " + id + " does not exist in the simulated database."), logs, hints, "PRODUCT_NOT_FOUND", en);
            }
        } 
        // Rule 4, 5, 6, 7: POST /products
        else if (path.equals("/products") && method.equals("POST")) {
            Object body = request.getBody();
            if (body == null) {
                hints.add(text(en, "O método POST exige que os dados do novo recurso sejam enviados no payload (body).", "POST requires the new resource's data to be sent in the payload (body)."));
                return buildErrorResponse(400, "Bad Request", text(en, "Ausência de payload.", "Missing payload."), logs, hints, "MISSING_BODY", en);
            }
            if (!(body instanceof Map)) {
                hints.add(text(en, "Certifique-se de enviar um JSON válido no formato chave-valor (objeto).", "Make sure you send valid JSON in key-value format (an object)."));
                return buildErrorResponse(400, "Bad Request", text(en, "JSON inválido ou não é um objeto.", "Invalid JSON, or not an object."), logs, hints, "INVALID_JSON", en);
            }
            String contentType = getHeaderIgnoreCase(request.getHeaders(), "Content-Type");
            if (!isJsonContentType(contentType)) {
                hints.add(text(en, "Envie o header Content-Type: application/json para informar que o payload é JSON.", "Send the Content-Type: application/json header to declare that the payload is JSON."));
                return buildErrorResponse(415, "Unsupported Media Type", text(en, "Esta rota aceita apenas payloads application/json.", "This route only accepts application/json payloads."), logs, hints, "UNSUPPORTED_MEDIA_TYPE", en);
            }
            Map<?, ?> mapBody = (Map<?, ?>) body;
            if (!mapBody.containsKey("name") || mapBody.get("name") == null || mapBody.get("name").toString().trim().isEmpty()) {
                hints.add(text(en, "A API de produtos exige que o campo 'name' seja fornecido para criar um produto.", "The products API requires the 'name' field to create a product."));
                return buildErrorResponse(422, "Unprocessable Entity", text(en, "Campo obrigatório 'name' ausente.", "Required field 'name' is missing."), logs, hints, "MISSING_REQUIRED_FIELD", en);
            }
            return buildProductCreatedResponse(mapBody, logs, hints, en);
        }
        // Method not allowed on the existing /products routes
        else if (path.equals("/products") || path.matches("/products/\\d+")) {
            hints.add(text(en, "Verifique qual método HTTP é suportado nesta rota.", "Check which HTTP method this route supports."));
            return buildErrorResponse(405, "Method Not Allowed", text(en, "Método " + method + " não suportado nesta rota.", "Method " + method + " is not supported on this route."), logs, hints, "METHOD_NOT_ALLOWED", en);
        }
        // Rule 8, 9, 10: /secure
        else if (path.equals("/secure") && method.equals("GET")) {
            Map<String, String> headers = request.getHeaders();
            String auth = getHeaderIgnoreCase(headers, "Authorization");
            if (auth == null || auth.trim().isEmpty()) {
                hints.add(text(en, "Rotas protegidas requerem um header de Authorization.", "Protected routes require an Authorization header."));
                return buildErrorResponse(401, "Unauthorized", text(en, "Header Authorization ausente.", "Missing Authorization header."), logs, hints, "MISSING_AUTH", en);
            }
            if (!auth.equals("Bearer demo-token")) {
                hints.add(text(en, "O token fornecido expirou ou é inválido. Tente usar 'Bearer demo-token'.", "The token has expired or is invalid. Try 'Bearer demo-token'."));
                return buildErrorResponse(401, "Unauthorized", text(en, "Token inválido ou expirado.", "Invalid or expired token."), logs, hints, "INVALID_TOKEN", en);
            }
            return buildSecureSuccessResponse(logs, hints, en);
        }
        else if (path.equals("/secure")) {
            return buildErrorResponse(405, "Method Not Allowed", text(en, "Método " + method + " não suportado nesta rota.", "Method " + method + " is not supported on this route."), logs, hints, "METHOD_NOT_ALLOWED", en);
        }
        // Rule 11: /unknown
        else {
            hints.add(text(en, "Essa rota não foi implementada neste servidor.", "This route is not implemented on this server."));
            return buildErrorResponse(404, "Not Found", text(en, "A rota " + path + " não existe.", "The route " + path + " does not exist."), logs, hints, "ROUTE_NOT_FOUND", en);
        }
    }

    private SandboxHttpResponse buildProductsListResponse(List<String> logs, List<String> hints, boolean en) {
        SandboxHttpResponse response = new SandboxHttpResponse();
        response.setStatusCode(200);
        response.setStatusText("OK");
        response.setResponseHeaders(Map.of("Content-Type", "application/json"));
        response.setResponseBody(Map.of("items", List.of(
            Map.of("id", 1, "name", text(en, "Produto Demo", "Demo Product")),
            Map.of("id", 2, "name", text(en, "Produto Secundário", "Second Product"))
        )));
        logs.add(text(en, "Consulta simulada executada.", "Simulated query executed."));
        logs.add(text(en, "Resposta 200 OK retornada.", "200 OK response returned."));
        hints.add(text(en, "GET é usado para buscar dados sem alterar o estado do servidor.", "GET is used to fetch data without changing the server state."));
        response.setLogs(logs);
        response.setHints(hints);
        response.setMatchedRule("GET_PRODUCTS");
        return response;
    }

    private SandboxHttpResponse buildProductDetailResponse(List<String> logs, List<String> hints, boolean en) {
        SandboxHttpResponse response = new SandboxHttpResponse();
        response.setStatusCode(200);
        response.setStatusText("OK");
        response.setResponseHeaders(Map.of("Content-Type", "application/json"));
        response.setResponseBody(Map.of("id", 1, "name", text(en, "Produto Demo", "Demo Product"), "price", 99.90));
        logs.add(text(en, "Busca por ID=1 simulada com sucesso.", "Simulated lookup for ID=1 succeeded."));
        hints.add(text(en, "Path params (ex: /products/1) são usados para identificar um recurso específico.", "Path params (e.g. /products/1) identify a specific resource."));
        response.setLogs(logs);
        response.setHints(hints);
        response.setMatchedRule("GET_PRODUCT_DETAIL");
        return response;
    }

    private SandboxHttpResponse buildProductCreatedResponse(Map<?, ?> body, List<String> logs, List<String> hints, boolean en) {
        SandboxHttpResponse response = new SandboxHttpResponse();
        response.setStatusCode(201);
        response.setStatusText("Created");
        response.setResponseHeaders(Map.of("Content-Type", "application/json", "Location", "/products/3"));
        Map<String, Object> respBody = new HashMap<>();
        respBody.put("id", 3);
        respBody.put("name", body.get("name"));
        respBody.put("createdAt", "2026-04-26T12:00:00Z");
        response.setResponseBody(respBody);
        logs.add(text(en, "Payload processado.", "Payload processed."));
        logs.add(text(en, "Recurso salvo simuladamente com ID=3.", "Resource saved in the simulation with ID=3."));
        hints.add(text(en, "O código 201 Created é a resposta padrão para criação bem-sucedida de um recurso.", "201 Created is the standard response when a resource is created successfully."));
        response.setLogs(logs);
        response.setHints(hints);
        response.setMatchedRule("POST_PRODUCTS");
        return response;
    }

    private SandboxHttpResponse buildSecureSuccessResponse(List<String> logs, List<String> hints, boolean en) {
        SandboxHttpResponse response = new SandboxHttpResponse();
        response.setStatusCode(200);
        response.setStatusText("OK");
        response.setResponseHeaders(Map.of("Content-Type", "application/json"));
        response.setResponseBody(Map.of("message", text(en, "Acesso concedido aos dados sigilosos", "Access granted to the confidential data"), "user", "admin"));
        logs.add(text(en, "Token Bearer validado com sucesso.", "Bearer token validated."));
        hints.add(text(en, "O backend usou o token do header Authorization para te identificar e autorizar a requisição.", "The backend used the token in the Authorization header to identify you and authorize the request."));
        response.setLogs(logs);
        response.setHints(hints);
        response.setMatchedRule("GET_SECURE_OK");
        return response;
    }

    private SandboxHttpResponse buildErrorResponse(int statusCode, String statusText, String message, List<String> logs, List<String> hints, String rule, boolean en) {
        SandboxHttpResponse response = new SandboxHttpResponse();
        response.setStatusCode(statusCode);
        response.setStatusText(statusText);
        response.setResponseHeaders(Map.of("Content-Type", "application/json"));
        response.setResponseBody(Map.of("error", statusText, "message", message));
        logs.add(text(en, "Erro validado localmente pelo Sandbox (Status " + statusCode + ").", "Error produced locally by the Sandbox (status " + statusCode + ")."));
        response.setLogs(logs);
        response.setHints(hints);
        response.setMatchedRule(rule);
        return response;
    }

    private static String text(boolean en, String portuguese, String english) {
        return en ? english : portuguese;
    }

    private String getHeaderIgnoreCase(Map<String, String> headers, String key) {
        if (headers == null) return null;
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean isJsonContentType(String contentType) {
        if (contentType == null) return false;
        String mediaType = contentType.split(";", 2)[0].trim();
        String normalizedMediaType = mediaType.toLowerCase(Locale.ROOT);
        return normalizedMediaType.equals("application/json")
                || (normalizedMediaType.startsWith("application/") && normalizedMediaType.endsWith("+json"));
    }
}
