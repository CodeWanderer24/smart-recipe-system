import os
from langchain_community.document_loaders import DirectoryLoader, TextLoader
from langchain_text_splitters import RecursiveCharacterTextSplitter
from langchain_huggingface import HuggingFaceEmbeddings
from langchain_qdrant import QdrantVectorStore
from qdrant_client import QdrantClient


def start_ingest():
    print("=" * 60)
    print("🚀 开始知识库向量化 (解决编码问题版)...")
    print("=" * 60)

    # 1. 加载文档 (强制 UTF-8 编码)
    kb_path = './data/knowledge/'
    try:
        loader = DirectoryLoader(
            kb_path,
            glob="**/*.txt",
            loader_cls=TextLoader,
            loader_kwargs={'encoding': 'utf-8'}
        )
        docs = loader.load()
        print(f"📖 步骤1: 成功加载了 {len(docs)} 个 UTF-8 文档")
    except Exception as e:
        print(f"❌ 加载文档失败: {e}")
        return

    # 2. 文本切分
    text_splitter = RecursiveCharacterTextSplitter(chunk_size=500, chunk_overlap=50)
    split_docs = text_splitter.split_documents(docs)
    print(f"✂️ 步骤2: 切分为 {len(split_docs)} 个知识片段")

    # 3. 初始化本地 Embedding (M3E)
    print("🧮 步骤3: 初始化本地 Embedding 模型 (M3E)...")
    embeddings = HuggingFaceEmbeddings(model_name="moka-ai/m3e-small")

    # 4. 连接 Qdrant 并存入
    print("💾 步骤4: 存入 Qdrant 向量库...")
    try:
        qdrant = QdrantVectorStore.from_documents(
            split_docs,
            embeddings,
            url="http://localhost:6333",
            collection_name="nutrition_kb",
            force_recreate=True
        )
        print(f"✅ 成功！已存入 {len(split_docs)} 个片段到 collection: nutrition_kb")

    except Exception as e:
        print(f"❌ 存入失败，错误详情: {e}")


if __name__ == "__main__":
    start_ingest()