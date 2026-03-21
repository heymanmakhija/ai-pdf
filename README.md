# AI PDF Search API

Spring Boot service that loads a PDF into `pgvector`, retrieves the most relevant chunks for a question, and asks an OpenAI chat model to answer using only the retrieved document context.

## How It Works

1. On startup, the app checks the `vector_store` table.
2. If the table is empty, it reads [`grok_system_design_interview.pdf`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/resources/grok_system_design_interview.pdf), splits it into chunks, and stores embeddings in PostgreSQL with `pgvector`.
3. The API accepts a question through `GET /`.
4. The app runs a similarity search with `topK(5)`.
5. The retrieved text is injected into a prompt and sent to the OpenAI chat model.

Core implementation:

- [`SearchController.java`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/java/com/mak/SearchController.java)
- [`DataLoader.java`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/java/com/mak/DataLoader.java)
- [`application.yaml`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/resources/application.yaml)
- [`compose.yaml`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/compose.yaml)

## Tech Stack

- Java 17
- Spring Boot
- Spring AI
- OpenAI chat model
- PostgreSQL + `pgvector`
- Gradle

## Prerequisites

- Java 17
- Docker
- An OpenAI API key

## Configuration

The application is configured in [`application.yaml`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/resources/application.yaml).

Default local database settings:

- Database: `mydatabase`
- Username: `myuser`
- Password: `secret`
- Port: `5433`

Notes:

- The project is pinned to Java 17 through [`gradle.properties`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/gradle.properties), so `./gradlew` uses the correct JDK even if your shell default is older.
- Port `5433` is used intentionally to avoid conflicts with a local PostgreSQL server already running on the default `5432`.

Set your OpenAI API key before starting the app:

```bash
export OPENAI_API_KEY=your_openai_api_key
```

## Run Locally

Start PostgreSQL with `pgvector`:

```bash
docker compose up -d
```

Start the application:

```bash
./gradlew bootRun
```

If you change Docker or database settings, recreate the database container:

```bash
docker compose down -v
docker compose up -d
```

Run tests:

```bash
./gradlew test
```

## API

### Ask a Question

`GET /?question=<your-question>`

Query parameter:

- `question` - required string

Response:

- Plain text answer generated from the retrieved PDF content

Example:

```http
GET http://localhost:8080/?question=What%20is%20database%20sharding%3F
```

## Swagger UI

After starting the application, open:

```text
http://localhost:8080/swagger-ui/index.html
```

Raw OpenAPI spec:

```text
http://localhost:8080/v3/api-docs
```

## API Usage Examples

### cURL

```bash
curl --get "http://localhost:8080/" \
  --data-urlencode "question=What is database sharding?"
```

### JavaScript

```js
const question = "How does a load balancer improve scalability?";
const url = `http://localhost:8080/?question=${encodeURIComponent(question)}`;

const response = await fetch(url);
const answer = await response.text();

console.log(answer);
```

### Python

```python
import requests

question = "What is caching and why is it useful?"
response = requests.get(
    "http://localhost:8080/",
    params={"question": question},
    timeout=30,
)

print(response.text)
```

### Java

```java
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class SearchApiExample {
    public static void main(String[] args) throws Exception {
        String question = "Explain vertical scaling vs horizontal scaling";
        String encodedQuestion = URLEncoder.encode(question, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/?question=" + encodedQuestion))
                .GET()
                .build();

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println(response.body());
    }
}
```

## Notes

- The PDF is ingested only when `vector_store` is empty.
- Ingestion is batched in small groups to reduce rate-limit pressure during embedding creation.
- The endpoint currently returns plain text, not JSON.
- The prompt instructs the model to answer only from retrieved document content and say it does not know when the answer is missing.

## Troubleshooting

If startup fails:

- Confirm PostgreSQL is running on port `5433`.
- Confirm the `vector_store` table and `vector` extension can be created.
- Confirm `OPENAI_API_KEY` is set to a valid key. The app will not start without it because Spring AI needs it to create the embedding model.
- Check that the model configured in [`application.yaml`](/Users/hemantmakhija/Documents/Coding Stuff/PersonalProjects/SB/ai-pdf/src/main/resources/application.yaml) is available to your API key.
