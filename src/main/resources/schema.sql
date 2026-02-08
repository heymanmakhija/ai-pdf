create EXTENSION IF NOT EXISTS vector;
create EXTENSION IF NOT EXISTS hstore;
create EXTENSION IF NOT EXISTS "uuid-ossp";

create TABLE IF NOT EXISTS vector_store (
	id uuid DEFAULT uuid_generate_v4() PRIMARY KEY,
	content text,
	metadata json,
	embedding vector(1536) -- 1536 is the default embedding dimension
);

create index on vector_store USING HNSW (embedding vector_cosine_ops);