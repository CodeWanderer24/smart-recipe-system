import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class CsvToSql {
    public static void main(String[] args) throws Exception {
        String csvFile = "ingredient_import_template.csv";
        String sqlFile = "insert_ingredients.sql";

        List<String> lines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        }
        lines.remove(0);

        List<String[]> parsedRows = new ArrayList<>();
        for (String line : lines) {
            List<String> columns = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            boolean inQuotes = false;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '"') {
                    if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = !inQuotes;
                    }
                } else if (c == ',' && !inQuotes) {
                    columns.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
            columns.add(current.toString());
            while (columns.size() < 12) {
                columns.add("");
            }
            parsedRows.add(columns.toArray(new String[0]));
        }

        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(sqlFile), StandardCharsets.UTF_8))) {
            pw.println("-- Auto-generated from ingredient_import_template.csv");
            pw.println("USE `smart_recipe_db`;");
            pw.println("SET NAMES utf8mb4;");
            pw.println();

            pw.println("DELETE FROM `ingredient_base` WHERE 1=1;");
            pw.println();

            // Fixed columns list to match actual MySQL schema (removed status,
            // created_date) and ADDED id
            pw.println(
                    "INSERT IGNORE INTO `ingredient_base` (`id`, `name`, `category`, `energy_kcal`, `protein_g`, `fat_g`, `carbs_g`, `sodium_mg`, `purine_mg`, `gi_value`, `allergen_tags`, `religious_tags`, `substitute_tags`) VALUES");

            long baseId = 1860000000000000000L; // Mock MyBatis-plus snowflake ID
            for (int i = 0; i < parsedRows.size(); i++) {
                String[] row = parsedRows.get(i);

                long id = baseId + i;
                String name = formatSqlString(row[0]);
                String category = formatSqlString(row[1]);
                String energy = formatSqlDecimal(row[2]);
                String protein = formatSqlDecimal(row[3]);
                String fat = formatSqlDecimal(row[4]);
                String carbs = formatSqlDecimal(row[5]);
                String sodium = formatSqlDecimal(row[6]);
                String purine = formatSqlDecimal(row[7]);
                String gi = formatSqlDecimal(row[8]);

                String allergen = formatSqlString(row[9]);
                String religious = formatSqlString(row[10]);
                String substitute = formatSqlString(row[11]);

                String line = String.format("  (%d, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)",
                        id, name, category, energy, protein, fat, carbs, sodium, purine, gi, allergen, religious,
                        substitute);

                if (i < parsedRows.size() - 1) {
                    pw.println(line + ",");
                } else {
                    pw.println(line + ";");
                }
            }
        }
        System.out.println("SQL Script generated successfully.");
    }

    private static String formatSqlString(String val) {
        if (val == null || val.trim().isEmpty() || val.equals("\"[]\"") || val.equals("[]")) {
            return "NULL";
        }

        // Remove enclosing "" if it comes from CSV escaping of JSON
        if (val.startsWith("\"") && val.endsWith("\"") && val.length() > 1 && val.contains("[")) {
            val = val.substring(1, val.length() - 1);
        }

        // Replace "" with " which was escaped inside CSV
        val = val.replace("\"\"", "\"");

        // Escape for SQL single quotes
        return "'" + val.replace("\\", "\\\\").replace("'", "''") + "'";
    }

    private static String formatSqlDecimal(String val) {
        if (val == null || val.trim().isEmpty()) {
            return "NULL";
        }
        try {
            Double.parseDouble(val.trim());
            return val.trim();
        } catch (Exception e) {
            return "NULL";
        }
    }
}
