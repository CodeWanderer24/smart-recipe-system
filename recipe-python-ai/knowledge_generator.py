import os
import time
import json
from duckduckgo_search import DDGS
from openai import OpenAI
from config import config

# ================= 配置区域 =================
# 搜索关键词配置
TASKS = [
    {
        "file": "./data/knowledge/dietary_guidelines.txt",
        "keywords": ["中国居民膳食指南2022核心要点", "健康烹饪少油少盐技巧", "科学饮水建议"],
        "prompt": "你是一个营养学专家。请根据搜索结果，总结《中国居民膳食指南2022》的核心原则、具体的烹饪建议、饮水建议。要求：条目化，数据准确，适合作为RAG知识库使用。"
    },
    {
        "file": "./data/knowledge/chronic_disease_diet.txt",
        "keywords": ["高血压糖尿病痛风饮食红线", "常见食物嘌呤含量等级表", "常见食材GI值(升糖指数)查询表"],
        "prompt": "你是一个临床营养师。请根据搜索结果，详细列出高血压、糖尿病、痛风患者的饮食红线、适宜食材。特别是要包含一份详细的‘常见食物嘌呤分类’和‘食物GI值参考表’。要求：分类清晰，医学逻辑严密。"
    },
    {
        "file": "./data/knowledge/ingredient_benefits.txt",
        "keywords": ["常见蔬菜水果营养功效百科", "常见肉类营养价值", "药食同源食材功效"],
        "prompt": "你是一个食材百科专家。请总结常见蔬菜、水果、肉类、豆类的核心营养价值和对人体的功效。例如：番茄富含番茄红素可抗氧化。要求：涵盖全面，描述科学。"
    }
]

client = OpenAI(
    api_key=config.OPENAI_API_KEY,
    base_url=config.OPENAI_BASE_URL
)


def get_real_info(keywords):
    """通过 DuckDuckGo 获取搜索摘要"""
    results = []
    with DDGS() as ddgs:
        for kw in keywords:
            print(f"🔍 正在互联网搜索: {kw}...")
            search_data = list(ddgs.text(kw, max_results=5))
            for r in search_data:
                results.append(f"来源: {r['href']}\n内容: {r['body']}")
            time.sleep(1)  # 频率限制
    return "\n\n".join(results)


def generate_kb_files():
    """主逻辑：搜索 -> 总结 -> 写入文件"""
    # 确保目录存在
    os.makedirs("./data/knowledge/", exist_ok=True)

    for task in TASKS:
        print(f"\n🚀 正在处理文件: {task['file']}")

        # 1. 联网搜索
        raw_context = get_real_info(task['keywords'])

        # 2. 调用 LLM 进行结构化总结
        print(f"🤖 正在调用 AI 整理知识点...")
        try:
            response = client.chat.completions.create(
                model=config.LLM_MODEL,
                messages=[
                    {"role": "system", "content": task['prompt']},
                    {"role": "user",
                     "content": f"请根据以下搜索到的实时资料进行整理，确保数据（如GI值、嘌呤值）真实有效：\n\n{raw_context}"}
                ],
                temperature=0.3
            )

            content = response.choices[0].message.content

            # 3. 写入文件
            with open(task['file'], 'w', encoding='utf-8') as f:
                f.write(content)
            print(f"✅ 文件已生成: {task['file']}")

        except Exception as e:
            print(f"❌ 处理失败: {e}")


if __name__ == "__main__":
    start_time = time.time()
    generate_kb_files()
    print(f"\n✨ 全部真实知识库文件已生成完毕！耗时: {int(time.time() - start_time)}s")