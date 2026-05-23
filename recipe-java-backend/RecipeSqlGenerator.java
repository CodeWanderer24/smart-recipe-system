import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class RecipeSqlGenerator {

    static long currentRecipeId = 2000000000000000000L;
    static long currentRelId = 3000000000000000000L;

    // Map ingredient names to their IDs we just generated (starts from
    // 1860000000000000000L)
    // For simplicity we will query the DB, or we can just mock the generation by
    // fetching the map first.
    // Instead of doing complicated queries here, I will just output SQL that uses
    // subqueries:
    // (SELECT id FROM ingredient_base WHERE name = '...')

    public static void main(String[] args) throws Exception {
        String sqlFile = "insert_recipes.sql";

        List<RecipeDef> recipes = buildRecipes();

        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(sqlFile), StandardCharsets.UTF_8))) {
            pw.println("USE `smart_recipe_db`;");
            pw.println("SET NAMES utf8mb4;");
            pw.println("DELETE FROM `recipe_ingredient_rel` WHERE 1=1;");
            pw.println("DELETE FROM `recipe` WHERE 1=1;");
            pw.println();

            // Insert Recipes
            pw.println(
                    "INSERT INTO `recipe` (`id`, `recipe_name`, `cover_url`, `cuisine_type`, `spiciness_level`, `sweetness_level`, `saltiness_level`, `req_appliance`, `prep_time_min`, `suit_special_stage`, `cooking_steps`, `total_kcal`, `is_high_sodium`, `is_high_gi`) VALUES");
            for (int i = 0; i < recipes.size(); i++) {
                RecipeDef r = recipes.get(i);

                String suitSpecial = r.suitSpecialStage.isEmpty() ? "NULL"
                        : "'" + escapeSql(toJsonArray(r.suitSpecialStage)) + "'";
                String steps = "'" + escapeSql(r.cookingStepsJson) + "'";
                String appliance = r.reqAppliance == null ? "NULL" : "'" + r.reqAppliance + "'";

                String line = String.format("  (%d, '%s', '%s', '%s', %d, %d, %d, %s, %d, %s, %s, %d, %d, %d)",
                        r.id, escapeSql(r.name), escapeSql(r.coverUrl), r.cuisineType, r.spiciness, r.sweetness,
                        r.saltiness,
                        appliance, r.prepTime, suitSpecial, steps, r.totalKcal, r.isHighSodium,
                        r.isHighGi);

                pw.println(line + (i == recipes.size() - 1 ? ";" : ","));
            }
            pw.println();

            // Insert Relations
            pw.println(
                    "INSERT INTO `recipe_ingredient_rel` (`id`, `recipe_id`, `ingredient_id`, `amount_g`, `is_substitutable`) VALUES");
            List<String> relLines = new ArrayList<>();
            for (RecipeDef r : recipes) {
                for (IngredientRel rel : r.ingredients) {
                    relLines.add(String.format(
                            "  (%d, %d, IFNULL((SELECT id FROM `ingredient_base` WHERE name = '%s' LIMIT 1), 1860000000000000000), %d, %d)",
                            currentRelId++, r.id, escapeSql(rel.name), rel.amountG,
                            rel.isSubstitutable ? 1 : 0));
                }
            }

            for (int i = 0; i < relLines.size(); i++) {
                pw.println(relLines.get(i) + (i == relLines.size() - 1 ? ";" : ","));
            }

            // Fix nulls if any ingredient wasn't found
            pw.println();
            pw.println("DELETE FROM `recipe_ingredient_rel` WHERE `ingredient_id` IS NULL;");

        }
        System.out.println("Generated insert_recipes.sql with " + recipes.size() + " recipes.");
    }

    static String escapeSql(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\").replace("'", "''");
    }

    static String toJsonArray(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            sb.append("\"").append(list.get(i)).append("\"");
            if (i < list.size() - 1)
                sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    static List<RecipeDef> buildRecipes() {
        List<RecipeDef> list = new ArrayList<>();

        list.add(new RecipeDef("番茄炒蛋", "https://example.com/tomato_egg.jpg", "OTHER", 0, 3, 3, null, 15, 1, 300, 0, 0)
                .addIngredient("番茄", 300, "切块", 0)
                .addIngredient("鸡蛋", 150, "打散", 0)
                .addIngredient("大豆油", 15, "炒制", 0)
                .addIngredient("食用盐", 3, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"番茄切块，鸡蛋打散\",\"img_url\":\"\",\"timer_sec\":0},{\"step\":2,\"desc\":\"起锅烧油，炒熟鸡蛋盛出\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"另起锅炒软番茄，加入鸡蛋和盐翻炒均匀\",\"img_url\":\"\",\"timer_sec\":180}]"));

        list.add(new RecipeDef("青椒肉丝", "https://example.com/qingjiao_rousi.jpg", "SICHUAN", 1, 1, 4, null, 20, 2, 450,
                0, 0)
                .addIngredient("青椒", 200, "切丝", 1)
                .addIngredient("猪肉(瘦)", 150, "切丝", 1)
                .addIngredient("大豆油", 15, "炒制", 0)
                .addIngredient("生抽", 10, "调味", 0)
                .addIngredient("食用盐", 2, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"肉丝加料酒生抽腌制上浆\",\"img_url\":\"\",\"timer_sec\":600},{\"step\":2,\"desc\":\"热锅凉油，滑熟肉丝盛出\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"下青椒丝煸炒，倒入肉丝调味出锅\",\"img_url\":\"\",\"timer_sec\":120}]"));

        list.add(new RecipeDef("清炒土豆丝", "https://example.com/potato.jpg", "NORTHERN", 0, 1, 3, null, 15, 1, 280, 0, 1) // 土豆高GI
                .addIngredient("大蒜", 10, "切末", 1)
                .addIngredient("大葱", 10, "切片", 1)
                .addIngredient("菜籽油", 15, "炒制", 0)
                .addIngredient("白醋", 10, "调味", 0)
                .addIngredient("食用盐", 3, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"土豆切粗细均匀的丝，泡水洗去淀粉\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"起锅烧油爆香葱蒜\",\"img_url\":\"\",\"timer_sec\":30},{\"step\":3,\"desc\":\"下土豆丝大火快炒，加盐和白醋\",\"img_url\":\"\",\"timer_sec\":180}]"));

        list.add(new RecipeDef("麻婆豆腐", "https://example.com/mapo.jpg", "SICHUAN", 3, 1, 4, null, 25, 2, 500, 1, 0) // 豆瓣酱高钠
                .addIngredient("南豆腐", 300, "切方块", 0)
                .addIngredient("牛肉(肥瘦)", 50, "剁肉沫", 1)
                .addIngredient("豆瓣酱", 25, "炒红油", 0)
                .addIngredient("花椒", 5, "碾碎", 0)
                .addIngredient("菜籽油", 20, "炒制", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"豆腐切块冷水下锅焯水\",\"img_url\":\"\",\"timer_sec\":180},{\"step\":2,\"desc\":\"起锅烧油，炒香肉沫和豆瓣酱\",\"img_url\":\"\",\"timer_sec\":180},{\"step\":3,\"desc\":\"下豆腐轻推，加适量水煮入味，勾芡撒花椒粉出锅\",\"img_url\":\"\",\"timer_sec\":300}]"));

        list.add(new RecipeDef("清蒸鲈鱼", "https://example.com/luyu.jpg", "CANTONESE", 0, 1, 2, null, 20, 1, 250, 0, 0)
                .addIngredient("鲈鱼", 500, "处理干净划花刀", 0)
                .addIngredient("生姜", 20, "切丝", 0)
                .addIngredient("大葱", 20, "切丝", 0)
                .addIngredient("生抽", 20, "淋汁", 0)
                .addIngredient("大豆油", 15, "泼热油", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鲈鱼洗净，盘底垫葱姜，鱼身铺葱姜\",\"img_url\":\"\",\"timer_sec\":0},{\"step\":2,\"desc\":\"水开上锅大火蒸8分钟\",\"img_url\":\"\",\"timer_sec\":480},{\"step\":3,\"desc\":\"倒掉蒸出来的腥水，挑去旧葱姜，铺上新葱姜丝，淋上蒸鱼豉油，泼热油\",\"img_url\":\"\",\"timer_sec\":60}]"));

        list.add(new RecipeDef("香菇炖鸡汤", "https://example.com/jitang.jpg", "OTHER", 0, 1, 3, null, 90, 1, 600, 0, 0)
                .addIngredient("老母鸡", 500, "切块焯水", 0)
                .addIngredient("香菇", 100, "泡发洗净", 1)
                .addIngredient("生姜", 15, "切片", 0)
                .addIngredient("食用盐", 5, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鸡块冷水下锅，加姜片焯水后捞出洗净\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"砂锅中放入鸡块、姜片和泡发的香菇，加足量清水\",\"img_url\":\"\",\"timer_sec\":0},{\"step\":3,\"desc\":\"大火烧开转小火压炖，出锅前加盐即可\",\"img_url\":\"\",\"timer_sec\":5400}]"));

        list.add(new RecipeDef("宫保鸡丁", "https://example.com/gongbao.jpg", "SICHUAN", 2, 3, 3, null, 30, 2, 550, 0, 0)
                .addIngredient("鸡胸肉", 250, "切丁", 1)
                .addIngredient("生花生米", 50, "油炸去皮", 0)
                .addIngredient("大葱", 30, "切段", 0)
                .addIngredient("干辣椒", 5, "切段", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .addIngredient("白砂糖", 10, "调味", 0)
                .addIngredient("陈醋", 10, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鸡肉丁加料酒、生抽、水淀粉腌制\",\"img_url\":\"\",\"timer_sec\":600},{\"step\":2,\"desc\":\"花生米炸熟放凉备用，调配糖醋汁\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":3,\"desc\":\"热锅凉油滑熟鸡丁，爆香葱段干辣椒，倒入料汁和鸡丁翻炒，最后加入花生米出锅\",\"img_url\":\"\",\"timer_sec\":180}]"));

        list.add(new RecipeDef("红烧肉", "https://example.com/hongshaorou.jpg", "ZHEJIANG", 0, 4, 4, null, 60, 2, 850, 1,
                0)
                .addIngredient("五花肉", 500, "切方块焯水", 0)
                .addIngredient("冰糖", 30, "炒糖色", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .addIngredient("老抽", 10, "上色", 0)
                .addIngredient("八角", 3, "香料", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"五花肉冷水焯水捞出沥干\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"小火炒化冰糖至枣红色，下五花肉翻炒上色\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":3,\"desc\":\"加入香料、生抽、老抽、热水，小火炖煮40分钟后大火收汁\",\"img_url\":\"\",\"timer_sec\":3000}]"));

        list.add(new RecipeDef("凉拌木耳", "https://example.com/muer.jpg", "OTHER", 1, 2, 4, null, 15, 1, 120, 0, 0)
                .addIngredient("黑木耳", 50, "泡发焯水", 0)
                .addIngredient("大蒜", 15, "切蒜末", 0)
                .addIngredient("香菜", 10, "切段", 0)
                .addIngredient("生抽", 15, "拌料", 0)
                .addIngredient("陈醋", 15, "拌料", 0)
                .addIngredient("芝麻香油", 5, "拌料", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"黑木耳温水泡发，清洗干净\",\"img_url\":\"\",\"timer_sec\":1200},{\"step\":2,\"desc\":\"水开下木耳焯水2分钟捞出过凉水备用\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"加入蒜末、香菜、生抽、陈醋、香油拌匀即可\",\"img_url\":\"\",\"timer_sec\":60}]"));

        list.add(new RecipeDef("糖醋排骨", "https://example.com/paigu.jpg", "ZHEJIANG", 0, 4, 3, null, 45, 2, 700, 0, 0)
                .addIngredient("猪排骨", 400, "斩段焯水", 0)
                .addIngredient("白砂糖", 40, "炒糖色及调味", 0)
                .addIngredient("陈醋", 30, "调味", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .addIngredient("生姜", 10, "切片", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"排骨冷水下锅加料酒焯水捞出洗净\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"起锅热油，下排骨煎至表面微黄。加入黄金比例糖醋汁（1酒2酱3糖4醋5水）\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":3,\"desc\":\"中小火焖煮30分钟，最后大火收汁并撒上白芝麻\",\"img_url\":\"\",\"timer_sec\":2100}]"));

        list.add(new RecipeDef("蒜蓉生菜", "https://example.com/shengcai.jpg", "CANTONESE", 0, 1, 3, null, 10, 1, 100, 0, 0)
                .addIngredient("生菜", 300, "洗净摘段", 0)
                .addIngredient("大蒜", 20, "剁细蒜蓉", 0)
                .addIngredient("蚝油", 15, "调汁", 0)
                .addIngredient("大豆油", 10, "炒制", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"水中加少量油盐，水开下生菜烫熟捞出装盘\",\"img_url\":\"\",\"timer_sec\":60},{\"step\":2,\"desc\":\"热锅凉油，下蒜蓉爆香，加入蚝油和少量清水熬煮浓稠\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"将蒜蓉酱汁淋在生菜上即可\",\"img_url\":\"\",\"timer_sec\":30}]"));

        list.add(new RecipeDef("干锅花菜", "https://example.com/ganguohuacai.jpg", "SICHUAN", 2, 1, 4, null, 20, 2, 350, 0,
                0)
                .addIngredient("花菜", 400, "掰小朵洗净", 0)
                .addIngredient("五花肉", 100, "切薄片", 1)
                .addIngredient("干辣椒", 5, "切段", 0)
                .addIngredient("大蒜", 15, "拍碎", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"花菜放入淡盐水中浸泡洗净，焯水或过油断生\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"起锅少量油，煸炒五花肉片至出油微焦，下蒜黄干辣椒爆香\",\"img_url\":\"\",\"timer_sec\":180},{\"step\":3,\"desc\":\"倒入花菜快速翻炒，加生抽及少量糖提鲜，大火翻匀出锅\",\"img_url\":\"\",\"timer_sec\":180}]"));

        list.add(new RecipeDef("辣椒炒肉", "https://example.com/lajiaocaorou.jpg", "SICHUAN", 3, 1, 4, null, 15, 2, 480, 0,
                0)
                .addIngredient("青椒", 200, "滚刀切块", 1)
                .addIngredient("前排肉", 150, "肥瘦分开切片", 1)
                .addIngredient("大蒜", 15, "拍扁", 0)
                .addIngredient("生抽", 10, "调味", 0)
                .addIngredient("老抽", 5, "上色", 0)
                .addIngredient("豆豉", 5, "增香", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"干锅不下油，先煸炒青椒至表面起虎皮状盛出\",\"img_url\":\"\",\"timer_sec\":180},{\"step\":2,\"desc\":\"热锅下肥猪肉煸炒出油脂，下瘦肉炒变色，加入蒜和豆豉爆香\",\"img_url\":\"\",\"timer_sec\":180},{\"step\":3,\"desc\":\"加入青椒，淋入酱油，大火快速翻炒均匀出锅\",\"img_url\":\"\",\"timer_sec\":90}]"));

        list.add(new RecipeDef("水煮鱼", "https://example.com/shuizhuyu.jpg", "SICHUAN", 3, 1, 4, null, 40, 3, 800, 1, 0)
                .addIngredient("草鱼", 800, "片鱼片剔骨", 1)
                .addIngredient("黄豆芽", 150, "垫底", 1)
                .addIngredient("干辣椒", 30, "切段", 0)
                .addIngredient("花椒", 15, "整粒", 0)
                .addIngredient("豆瓣酱", 40, "底料", 0)
                .addIngredient("大豆油", 100, "泼油", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鱼片用蛋清、料酒、生粉和盐腌制上浆\",\"img_url\":\"\",\"timer_sec\":600},{\"step\":2,\"desc\":\"豆芽焯水铺入盆底。另起锅炒香底料加水煮开排骨熬汤\",\"img_url\":\"\",\"timer_sec\":600},{\"step\":3,\"desc\":\"水开滑入鱼片煮熟连汤倒入盆中，撒上大量干辣椒花椒，烧热油泼上激发出香味\",\"img_url\":\"\",\"timer_sec\":300}]"));

        list.add(new RecipeDef("鲫鱼豆腐汤", "https://example.com/jiyutang.jpg", "ZHEJIANG", 0, 1, 2, null, 30, 2, 320, 0, 0)
                .addIngredient("鲫鱼", 400, "处理干净", 0)
                .addIngredient("北豆腐", 200, "切块", 1)
                .addIngredient("生姜", 15, "切片", 0)
                .addIngredient("大葱", 10, "切段", 0)
                .addIngredient("大豆油", 15, "煎鱼", 0)
                .addIngredient("食用盐", 4, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鲫鱼处理干净擦干水分，热锅下油，下鲫鱼两面煎至金黄\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"一定要加入足够的开水！加入姜片葱段\",\"img_url\":\"\",\"timer_sec\":30},{\"step\":3,\"desc\":\"大火煮10分钟至汤色奶白，加入豆腐块再煮5分钟，出锅加盐即可\",\"img_url\":\"\",\"timer_sec\":900}]"));

        list.add(new RecipeDef("鱼香肉丝", "https://example.com/yuxiangrousi.jpg", "SICHUAN", 2, 4, 3, null, 25, 2, 450, 0,
                0)
                .addIngredient("里脊肉", 200, "切丝腌制", 1)
                .addIngredient("黑木耳", 30, "泡发切丝", 0)
                .addIngredient("胡萝卜", 50, "切丝", 1)
                .addIngredient("豆瓣酱", 15, "炒红油", 0)
                .addIngredient("白砂糖", 15, "鱼香汁", 0)
                .addIngredient("香醋", 20, "鱼香汁", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"肉丝加料酒、胡椒粉、水淀粉上浆备用；木耳胡萝卜切丝\",\"img_url\":\"\",\"timer_sec\":600},{\"step\":2,\"desc\":\"调制鱼香汁：葱蒜末、生抽、醋、白糖、淀粉加水拌匀\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"热锅滑油炒熟肉丝盛出，留底油炒香豆瓣酱，下配菜炒软，下肉丝倒入料汁大火翻炒收汁\",\"img_url\":\"\",\"timer_sec\":300}]"));

        list.add(new RecipeDef("拍黄瓜", "https://example.com/paihuanggua.jpg", "NORTHERN", 0, 1, 3, null, 10, 1, 80, 0, 0)
                .addIngredient("大蒜", 15, "剁末", 0)
                .addIngredient("香菜", 10, "切段", 0)
                .addIngredient("生抽", 10, "调味", 0)
                .addIngredient("陈醋", 15, "调味", 0)
                .addIngredient("芝麻香油", 5, "调味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"黄瓜洗净，用刀背用力拍碎，切段装碗\",\"img_url\":\"\",\"timer_sec\":60},{\"step\":2,\"desc\":\"加入蒜末、香菜、生抽、陈醋、少许盐、白糖及香油\",\"img_url\":\"\",\"timer_sec\":60},{\"step\":3,\"desc\":\"拌匀即可，放入冰箱冷藏一会儿口感更佳\",\"img_url\":\"\",\"timer_sec\":30}]"));

        list.add(new RecipeDef("葱爆羊肉", "https://example.com/congbaoyangrou.jpg", "NORTHERN", 0, 1, 3, null, 15, 2, 420,
                0, 0)
                .addIngredient("羊肉片", 250, "解冻", 1)
                .addIngredient("大葱", 150, "斜刀切厚片", 0)
                .addIngredient("大豆油", 20, "爆炒", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .addIngredient("料酒", 10, "去腥", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"羊肉片用生抽、料酒抓匀稍作腌制\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":2,\"desc\":\"大葱斜切成大段剥开备用\",\"img_url\":\"\",\"timer_sec\":60},{\"step\":3,\"desc\":\"热锅宽油，猛火爆炒羊肉至变色，加入大葱段快速翻炒几下，加少许盐出锅\",\"img_url\":\"\",\"timer_sec\":120}]"));

        list.add(new RecipeDef("香菇滑鸡", "https://example.com/xiangGuhuaji.jpg", "CANTONESE", 0, 1, 3, null, 30, 2, 450,
                0, 0)
                .addIngredient("鸡腿肉", 300, "切块腌制", 1)
                .addIngredient("香菇", 100, "泡发切块", 1)
                .addIngredient("生姜", 10, "切片", 0)
                .addIngredient("生抽", 15, "调味", 0)
                .addIngredient("蚝油", 15, "鲜味", 0)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"鸡腿骨肉分离斩块，加生抽蚝油盐淀粉腌制入味\",\"img_url\":\"\",\"timer_sec\":900},{\"step\":2,\"desc\":\"香菇泡发洗净切块，垫在盘底，上面平铺鸡块和两片姜\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":3,\"desc\":\"水开上锅蒸20分钟至鸡肉完全熟透滑嫩\",\"img_url\":\"\",\"timer_sec\":1200}]"));

        list.add(new RecipeDef("烤红薯", "https://example.com/kaohongshu.jpg", "OTHER", 0, 4, 1, "OVEN", 45, 1, 400, 0, 1)
                .addIngredient("红薯", 400, "洗净擦干", 1)
                .withSteps(
                        "[{\"step\":1,\"desc\":\"挑选大小适中体型长的红薯，表面洗净泥沙擦干表面水分\",\"img_url\":\"\",\"timer_sec\":120},{\"step\":2,\"desc\":\"烤箱预热200度，红薯放在中层烤网上\",\"img_url\":\"\",\"timer_sec\":300},{\"step\":3,\"desc\":\"上下管200度烘烤40分钟，中途翻面，烤至用筷子可轻松扎透且渗出糖汁即可\",\"img_url\":\"\",\"timer_sec\":2400}]"));

        return list;
    }

    static class RecipeDef {
        long id;
        String name;
        String coverUrl;
        String cuisineType;
        int spiciness;
        int sweetness;
        int saltiness;
        String reqAppliance;
        int prepTime;
        List<String> suitSpecialStage = new ArrayList<>();
        int difficulty;
        String cookingStepsJson;
        int totalKcal;
        int isHighSodium;
        int isHighGi;

        List<IngredientRel> ingredients = new ArrayList<>();

        RecipeDef(String name, String coverUrl, String cuisineType, int spiciness, int sweetness, int saltiness,
                String reqAppliance, int prepTime, int difficulty, int totalKcal, int isHighSodium, int isHighGi) {
            this.id = RecipeSqlGenerator.currentRecipeId++;
            this.name = name;
            this.coverUrl = coverUrl;
            this.cuisineType = cuisineType;
            this.spiciness = spiciness;
            this.sweetness = sweetness;
            this.saltiness = saltiness;
            this.reqAppliance = reqAppliance;
            this.prepTime = prepTime;
            this.difficulty = difficulty;
            this.totalKcal = totalKcal;
            this.isHighSodium = isHighSodium;
            this.isHighGi = isHighGi;
        }

        RecipeDef addIngredient(String name, int amountG, String processMethod, int isSub) {
            this.ingredients.add(new IngredientRel(name, amountG, processMethod, isSub == 1));
            return this;
        }

        RecipeDef withSteps(String json) {
            this.cookingStepsJson = json;
            return this;
        }
    }

    static class IngredientRel {
        String name;
        int amountG;
        String processMethod;
        boolean isSubstitutable;

        IngredientRel(String name, int amountG, String processMethod, boolean isSubstitutable) {
            this.name = name;
            this.amountG = amountG;
            this.processMethod = processMethod;
            this.isSubstitutable = isSubstitutable;
        }
    }
}
