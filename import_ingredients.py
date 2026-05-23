import pymysql
import re

conn = pymysql.connect(
    host='localhost',
    user='root',
    password='123456',
    database='smart_recipe_db',
    charset='utf8mb4'
)

cursor = conn.cursor()

with open('insert_ingredients.sql', 'r', encoding='utf-8') as f:
    content = f.read()

pattern = r"\((\d+),\s*'([^']+)',\s*'([^']+)',\s*([\d.]+),\s*([\d.]+),\s*([\d.]+),\s*([\d.]+),\s*([\d.]+),\s*([\d.]+),\s*([\d.]+),\s*(NULL|'[^']*'),\s*(NULL|'[^']*'),\s*(NULL|'[^']*')\)"

matches = re.findall(pattern, content)

print(f"Found {len(matches)} ingredients to import")

insert_sql = """
INSERT IGNORE INTO ingredient_base 
(id, name, category, energy_kcal, protein_g, fat_g, carbs_g, sodium_mg, purine_mg, gi_value, allergen_tags, religious_tags, substitute_tags)
VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
"""

count = 0
for match in matches:
    try:
        id_val = int(match[0])
        name = match[1]
        category = match[2]
        energy = float(match[3])
        protein = float(match[4])
        fat = float(match[5])
        carbs = float(match[6])
        sodium = float(match[7])
        purine = float(match[8])
        gi = float(match[9])
        allergen = None if match[10] == 'NULL' else match[10].strip("'")
        religious = None if match[11] == 'NULL' else match[11].strip("'")
        substitute = None if match[12] == 'NULL' else match[12].strip("'")
        
        cursor.execute(insert_sql, (
            id_val, name, category, energy, protein, fat, carbs, 
            sodium, purine, gi, allergen, religious, substitute
        ))
        count += 1
    except Exception as e:
        print(f"Error inserting {match[1]}: {e}")

conn.commit()
cursor.close()
conn.close()

print(f"Successfully imported {count} ingredients")
