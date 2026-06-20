package com.travel.guide.service;

import com.fasterxml.jackson.databind.JsonNode;

public interface AiChatService {

    String chat(String prompt);

    JsonNode chatJson(String prompt);
}
