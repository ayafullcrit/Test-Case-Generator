package com.testgen.service;

import com.testgen.config.AppConfig;
import com.testgen.model.TestCase;
import org.json.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.util.*;

/**
 * Gọi Google Gemini API (Thay thế cho OpenAI để dùng MIỄN PHÍ).
 * Model mặc định: gemini-1.5-flash
 */
public class AIService {

    // Endpoint của Gemini API (Dùng v1 ổn định hơn)
    private static final String API_BASE_URL = "https://generativelanguage.googleapis.com/v1/models/";
    private static final String GROQ_BASE_URL = "https://api.groq.com/openai/v1/chat/completions";

    // ──────────────────────────────────────────────────────────────────
    // 1. Phân tích đề bài
    // ──────────────────────────────────────────────────────────────────
    public String analyzeProblem(String problemText) throws IOException, InterruptedException {
        String prompt = "You are an expert competitive programming judge.\n" +
                "Analyze the problem and return ONLY a valid JSON object with keys:\n" +
                "title, problem_type (array|graph|string|math|dp|tree|geometry|other),\n" +
                "input_format, output_format,\n" +
                "constraints (array of {name, min, max}),\n" +
                "has_special_judge (boolean),\n" +
                "time_limit_seconds (number),\n" +
                "memory_limit_mb (number).\n" +
                "No markdown, no explanation — just the JSON object.\n\n" +
                "Problem Statement:\n" + problemText;

        // Phân tích đề do Gemini đảm nhiệm
        return callGemini(prompt);
    }

    // ──────────────────────────────────────────────────────────────────
    // 2. Sinh test cases
    // ──────────────────────────────────────────────────────────────────
    public List<TestCase> generateTestCases(String problemText, String analysisJson, int count)
            throws IOException, InterruptedException {

        String prompt = "You are a competitive programming test data generator.\n" +
                "Generate test cases for the given problem.\n" +
                "Return ONLY a valid JSON array of objects, each with:\n" +
                "  \"type\": \"EDGE\" | \"RANDOM\" | \"SPECIAL\",\n" +
                "  \"description\": short explanation,\n" +
                "  \"input\": the exact input string (use \\n for newlines).\n" +
                "No markdown, no extra text.\n\n" +
                "Count: " + count + "\n" +
                "Problem:\n" + problemText + "\n\nAnalysis:\n" + analysisJson;

        // Sinh test do Groq đảm nhiệm
        String raw = callGroq(prompt);

        List<TestCase> list = new ArrayList<>();
        try {
            // Loại bỏ các ký tự markdown nếu AI lỡ trả về (vd: ```json ... ```)
            String cleanJson = raw.replaceAll("(?s)```(json)?", "").trim();
            JSONArray arr = new JSONArray(cleanJson);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                TestCase tc = new TestCase();
                String typeStr = o.optString("type", "RANDOM").toUpperCase();
                try {
                    tc.setType(TestCase.Type.valueOf(typeStr));
                } catch (Exception e) {
                    tc.setType(TestCase.Type.RANDOM);
                }
                tc.setInput(o.optString("input", "").replace("\\n", "\n"));
                tc.setDescription(o.optString("description", ""));
                list.add(tc);
            }
        } catch (JSONException e) {
            throw new IOException("Lỗi định dạng JSON từ AI: " + e.getMessage() + "\nRaw: " + raw);
        }
        return list;
    }

    // ──────────────────────────────────────────────────────────────────
    // 3. Sinh code C++
    // ──────────────────────────────────────────────────────────────────
    public String generateCode(String problemText, String codeType)
            throws IOException, InterruptedException {

        String instruction = "";
        switch (codeType.toUpperCase()) {
            case "AC":
                instruction = "Write a CORRECT and efficient C++ solution.\nThe code must pass all valid test cases.";
                break;
            case "WA":
                instruction = "Write a C++ solution that has a SUBTLE BUG causing Wrong Answer on some cases.\nThe code should look mostly correct but fail edge cases or overflow cases.";
                break;
            case "TLE":
                instruction = "Write a C++ solution that is CORRECT but has POOR TIME COMPLEXITY (e.g. O(n^2) or worse),\nso it times out on large inputs.";
                break;
            case "CHECKER":
                instruction = "Write a C++ checker (special judge) for this problem.\nThe checker reads: input file, expected output, contestant output (from stdin).\nPrint \"AC\" if contestant output is valid, \"WA\" otherwise.";
                break;
            default:
                instruction = "Write a correct C++ solution.";
        }

        String prompt = "You are an expert competitive programmer.\n" +
                "Return ONLY the C++ code — no markdown fences, no explanation.\n" +
                "Start directly with #include or using or int main.\n\n" +
                instruction + "\n\nProblem:\n" + problemText;

        // Sinh code do Groq đảm nhiệm
        String code = callGroq(prompt);
        // Làm sạch code nếu AI trả về trong ```cpp ... ```
        return code.replaceAll("(?s)```(cpp)?", "").trim();
    }

    // ──────────────────────────────────────────────────────────────────
    // 4. Trích xuất text từ ảnh (Vision)
    // ──────────────────────────────────────────────────────────────────
    public String extractTextFromImage(String base64Image, String mimeType)
            throws IOException, InterruptedException {
        // OCR do Gemini đảm nhiệm
        return extractTextFromImageGemini(base64Image, mimeType);
    }

    private String extractTextFromImageGroq(String base64Image, String mimeType)
            throws IOException, InterruptedException {
        String apiKey = AppConfig.getInstance().getGroqApiKey();
        String model = AppConfig.getInstance().getGroqModel();
        // Nếu đang dùng model text, tự động chuyển sang model vision của Groq để extract
        if (!model.contains("vision")) {
            model = "llama-3.2-11b-vision-preview";
        }

        JSONObject imageObj = new JSONObject()
                .put("type", "image_url")
                .put("image_url", new JSONObject()
                        .put("url", "data:" + mimeType + ";base64," + base64Image));

        JSONObject textObj = new JSONObject()
                .put("type", "text")
                .put("text", "Extract the full problem statement from this image. Return only the problem text, keep all formatting.");

        JSONObject message = new JSONObject()
                .put("role", "user")
                .put("content", new JSONArray().put(textObj).put(imageObj));

        JSONObject body = new JSONObject()
                .put("model", model)
                .put("messages", new JSONArray().put(message));

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(GROQ_BASE_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(30))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            throw new IOException("Groq Vision API lỗi " + resp.statusCode() + ":\n" + resp.body());
        }

        JSONObject json = new JSONObject(resp.body());
        return json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content").trim();
    }

    private String extractTextFromImageGemini(String base64Image, String mimeType)
            throws IOException, InterruptedException {
        String apiKey = AppConfig.getInstance().getGeminiApiKey();
        String model = AppConfig.getInstance().getGeminiModel();
        String url = API_BASE_URL + model + ":generateContent?key=" + apiKey;

        JSONObject promptPart = new JSONObject().put("text",
                "Extract the full problem statement from this image. Return only the problem text, keep all formatting.");
        JSONObject imagePart = new JSONObject()
                .put("inline_data", new JSONObject()
                        .put("mime_type", mimeType)
                        .put("data", base64Image));

        JSONObject content = new JSONObject()
                .put("parts", new JSONArray().put(promptPart).put(imagePart));

        JSONObject body = new JSONObject()
                .put("contents", new JSONArray().put(content));

        return executeRequest(url, body.toString());
    }

    // ──────────────────────────────────────────────────────────────────
    // Core: Gọi Gemini API
    // ──────────────────────────────────────────────────────────────────
    private String callAI(String prompt) throws IOException, InterruptedException {
        String provider = AppConfig.getInstance().getAiProvider();
        if ("groq".equalsIgnoreCase(provider)) {
            return callGroq(prompt);
        }
        return callGemini(prompt);
    }

    // ── Groq API (OpenAI-compatible) ──────────────────────────────
    private String callGroq(String prompt) throws IOException, InterruptedException {
        String apiKey = AppConfig.getInstance().getGroqApiKey();
        if (apiKey == null || apiKey.isBlank())
            throw new IOException("Groq API key chưa được cài đặt. Lấy key tại console.groq.com");

        String model = AppConfig.getInstance().getGroqModel();

        // Cấu trúc request theo chuẩn OpenAI
        JSONObject message = new JSONObject()
                .put("role", "user")
                .put("content", prompt);

        JSONObject body = new JSONObject()
                .put("model", model)
                .put("messages", new JSONArray().put(message))
                .put("temperature", 0.7)
                .put("max_tokens", 4096);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(GROQ_BASE_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(30))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            throw new IOException("Groq API lỗi " + resp.statusCode() + ":\n" + resp.body());
        }

        // Parse theo chuẩn OpenAI response
        JSONObject json = new JSONObject(resp.body());
        try {
            return json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content").trim();
        } catch (Exception e) {
            throw new IOException("Lỗi parse Groq response: " + resp.body());
        }
    }

    private String callGemini(String prompt) throws IOException, InterruptedException {
        String apiKey = AppConfig.getInstance().getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank())
            throw new IOException("API key chưa được cài đặt. Hãy lấy Gemini API Key tại aistudio.google.com");

        String model = AppConfig.getInstance().getGeminiModel();
        String url = API_BASE_URL + model + ":generateContent?key=" + apiKey;

        // Cấu trúc JSON của Gemini
        JSONObject textPart = new JSONObject().put("text", prompt);
        JSONObject content = new JSONObject().put("parts", new JSONArray().put(textPart));
        JSONObject body = new JSONObject().put("contents", new JSONArray().put(content));

        return executeRequest(url, body.toString());
    }

    private String executeRequest(String url, String body) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(30))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            throw new IOException("Gemini API lỗi " + resp.statusCode() + ":\n" + resp.body());
        }

        // Parse kết quả từ Gemini
        JSONObject json = new JSONObject(resp.body());
        try {
            return json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text").trim();
        } catch (Exception e) {
            throw new IOException("Không tìm thấy kết quả trong phản hồi từ AI: " + resp.body());
        }
    }
}
