package br.com.clrss.mom;

import java.util.List;

public record AlertPayload(
        String sender,
        String message,
        List<String> matchedWords,
        String timestamp
) {}