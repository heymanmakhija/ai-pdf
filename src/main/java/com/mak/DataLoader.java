package com.mak;

import jakarta.annotation.PostConstruct;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class DataLoader {

    private static final Logger logger = LoggerFactory.getLogger(DataLoader.class);

    private final VectorStore vectorStore;

    private final JdbcClient jdbcClient;

    @Value("${spring.ai.openai.api-key:}")
    private String openAiApiKey;

    @Value("classpath:/grok_system_design_interview.pdf")
    private Resource pdfResource;

    public DataLoader(VectorStore vectorStore, JdbcClient jdbcClient) {
        this.vectorStore = vectorStore;
        this.jdbcClient = jdbcClient;
    }

    @PostConstruct
    public void init() {
        Integer count =
                jdbcClient.sql("select COUNT(*) from vector_store")
                        .query(Integer.class)
                        .single();

        System.out.println("No of Records in the PG Vector Store = " + count);

        if (count == 0) {
            if (openAiApiKey == null || openAiApiKey.isBlank()) {
                logger.warn("Skipping PDF indexing because OPENAI_API_KEY is not configured. The app will start, but search results will remain empty until documents are indexed.");
                return;
            }

            System.out.println("Loading System Design PDF in the PG Vector Store");
            PdfDocumentReaderConfig config
                    = PdfDocumentReaderConfig.builder()
                    .withPagesPerDocument(1)
                    .build();

            PagePdfDocumentReader reader
                    = new PagePdfDocumentReader(pdfResource, config);

            var textSplitter = new TokenTextSplitter();
            var documents = textSplitter.apply(reader.get());
            
            // Process in small batches to avoid rate limits (40k TPM on free tier)
            int batchSize = 5;
            int totalBatches = (int) Math.ceil((double) documents.size() / batchSize);
            
            for (int i = 0; i < documents.size(); i += batchSize) {
                int end = Math.min(i + batchSize, documents.size());
                var batch = documents.subList(i, end);
                int currentBatch = (i / batchSize) + 1;
                
                System.out.printf("Processing batch %d/%d (%d documents)%n", 
                        currentBatch, totalBatches, batch.size());
                
                vectorStore.add(batch);
                
                // Wait between batches to respect rate limits (except for last batch)
                if (end < documents.size()) {
                    try {
                        Thread.sleep(5000); // 5 seconds delay between batches
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted while loading documents", e);
                    }
                }
            }

            System.out.println("Application is ready to Serve the Requests");
        }
    }
}
