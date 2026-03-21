package com.mak;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@Tag(name = "PDF Search", description = "Ask questions against the ingested PDF content")
public class SearchController {

    private final ChatModel chatModel;
    private final VectorStore vectorStore;

    public SearchController(ChatModel chatModel, VectorStore vectorStore) {
        this.chatModel = chatModel;
        this.vectorStore = vectorStore;
    }

    @GetMapping("/")
    @Operation(
            summary = "Ask a question about the PDF",
            description = "Runs vector similarity search over the ingested PDF and returns a plain-text answer."
    )
    public String simplify(
            @Parameter(description = "Question to ask against the ingested PDF", example = "What is database sharding?")
            @RequestParam(value = "question") String question) {

        String prompt = """
                Your task is to answer the questions about System Design. Use the information from the DOCUMENTS
                section to provide accurate answers. If unsure or if the answer isn't found in the DOCUMENTS section, 
                simply state that you don't know the answer.
                            
                QUESTION:
                {input}
                            
                DOCUMENTS:
                {documents}
                            
                """;
        PromptTemplate template
                = new PromptTemplate(prompt);
        Map<String, Object> promptsParameters = new HashMap<>();
        promptsParameters.put("input", question);
        promptsParameters.put("documents", findSimilarData(question));

        return chatModel
                .call(template.create(promptsParameters))
                .getResult()
                .getOutput()
                .getText();
    }

    private String findSimilarData(String question) {
        List<Document> documents =
                vectorStore.similaritySearch(SearchRequest.builder()
                        .query(question)
                        .topK(5)
                        .build());

        return documents
                .stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));

    }
}
