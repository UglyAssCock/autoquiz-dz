package com.autoquizdz.app.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object AssetDatabaseSeeder {

    data class StaticGuidesBundle(
        val terms: List<DictionaryTerm>,
        val licenceGuide: List<GuideChapter>,
        val violationsGuide: List<GuideChapter>,
        val aiTeacherTopics: List<AiTeacherTopic>,
    )

    @Volatile
    private var cachedGuides: StaticGuidesBundle? = null

    suspend fun ensureSeeded(context: Context, dao: AppDao) = withContext(Dispatchers.IO) {
        if (dao.countSigns() == 0) {
            val signsJson = readAssetText(context, "traffic_signs.json")
            val arr = JSONObject(signsJson).getJSONArray("signs")
            val entities = ArrayList<TrafficSignEntity>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entities.add(
                    TrafficSignEntity(
                        id = o.getString("id"),
                        orderIndex = o.getInt("orderIndex"),
                        category = o.getString("category"),
                        visualCode = o.getString("visualCode"),
                        nameAr = o.getString("nameAr"),
                        nameFr = o.getString("nameFr"),
                        meaning = o.getString("meaning"),
                        purpose = o.getString("purpose"),
                        driverAction = o.getString("driverAction"),
                        realExample = o.getString("realExample"),
                        relatedRule = o.getString("relatedRule"),
                        commonExamQuestion = o.getString("commonExamQuestion"),
                        relatedSignIds = o.optString("relatedSignIds", ""),
                    )
                )
            }
            dao.insertSignsIgnore(entities)
        }

        if (dao.countLessons() == 0) {
            val lessonsJson = readAssetText(context, "lessons.json")
            val arr = JSONObject(lessonsJson).getJSONArray("lessons")
            val entities = ArrayList<LessonEntity>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entities.add(
                    LessonEntity(
                        id = o.getInt("id"),
                        orderIndex = o.getInt("orderIndex"),
                        titleAr = o.getString("titleAr"),
                        level = o.getString("level"),
                        category = o.getString("category"),
                        summary = o.getString("summary"),
                        detailedExplanation = o.getString("detailedExplanation"),
                        importantLegalNote = o.getString("importantLegalNote"),
                        practicalExample = o.getString("practicalExample"),
                        relatedSignIds = o.optString("relatedSignIds", ""),
                        illustrationType = o.optString("illustrationType", "regulations"),
                    )
                )
            }
            dao.insertLessonsIgnore(entities)
        }

        // Situations: insert-ignore whenever the asset holds more than the database, so new
        // situations reach existing installs without touching the progress of solved ones.
        val sitArr = JSONObject(readAssetText(context, "road_situations.json")).getJSONArray("situations")
        if (dao.countSituations() < sitArr.length()) {
            val arr = sitArr
            val entities = ArrayList<RoadSituationEntity>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entities.add(
                    RoadSituationEntity(
                        id = o.getInt("id"),
                        titleAr = o.getString("titleAr"),
                        diagramType = o.getString("diagramType"),
                        category = o.getString("category"),
                        descriptionAr = o.getString("descriptionAr"),
                        questionAr = o.getString("questionAr"),
                        optionA = o.getString("optionA"),
                        optionB = o.getString("optionB"),
                        optionC = o.getString("optionC"),
                        optionD = o.optString("optionD", ""),
                        correctIndex = o.getInt("correctIndex"),
                        explanationAr = o.getString("explanationAr"),
                    )
                )
            }
            dao.insertSituationsIgnore(entities)
        }

        if (dao.countQuestions() < 1000) {
            val qJson = readAssetText(context, "questions_bank.json")
            val arr = JSONObject(qJson).getJSONArray("questions")
            val batch = ArrayList<QuestionEntity>(300)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                batch.add(
                    QuestionEntity(
                        id = o.getInt("id"),
                        code = o.getString("code"),
                        category = o.getString("category"),
                        difficulty = o.getString("difficulty"),
                        lessonId = o.getInt("lessonId"),
                        signId = o.optString("signId", ""),
                        diagramType = o.optString("diagramType", ""),
                        questionAr = o.getString("questionAr"),
                        optionA = o.getString("optionA"),
                        optionB = o.getString("optionB"),
                        optionC = o.getString("optionC"),
                        optionD = o.optString("optionD", ""),
                        correctIndex = o.getInt("correctIndex"),
                        explanationAr = o.getString("explanationAr"),
                        sourceType = o.optString("sourceType", "قانون المرور الجزائري"),
                    )
                )
                if (batch.size >= 300) {
                    dao.insertQuestionsIgnore(batch)
                    batch.clear()
                }
            }
            if (batch.isNotEmpty()) {
                dao.insertQuestionsIgnore(batch)
            }
        }

        if (dao.getAllAchievements().isEmpty()) {
            dao.insertAchievementsIgnore(defaultAchievements())
        }
    }

    fun loadStaticGuides(context: Context): StaticGuidesBundle {
        cachedGuides?.let { return it }
        val json = JSONObject(readAssetText(context, "dictionary_guide.json"))

        val termsArr = json.getJSONArray("terms")
        val terms = ArrayList<DictionaryTerm>(termsArr.length())
        for (i in 0 until termsArr.length()) {
            val o = termsArr.getJSONObject(i)
            terms.add(
                DictionaryTerm(
                    id = o.getInt("id"),
                    termAr = o.getString("termAr"),
                    termFr = o.getString("termFr"),
                    category = o.getString("category"),
                    definitionAr = o.getString("definitionAr"),
                )
            )
        }

        val licArr = json.getJSONArray("licenceGuide")
        val lic = ArrayList<GuideChapter>(licArr.length())
        for (i in 0 until licArr.length()) {
            val o = licArr.getJSONObject(i)
            lic.add(
                GuideChapter(
                    id = o.getString("id"),
                    titleAr = o.getString("titleAr"),
                    badgeOrRef = o.getString("badge"),
                    contentAr = o.getString("contentAr"),
                )
            )
        }

        val vioArr = json.getJSONArray("violationsGuide")
        val vio = ArrayList<GuideChapter>(vioArr.length())
        for (i in 0 until vioArr.length()) {
            val o = vioArr.getJSONObject(i)
            vio.add(
                GuideChapter(
                    id = o.getString("id"),
                    titleAr = o.getString("titleAr"),
                    badgeOrRef = o.getString("legalRef"),
                    contentAr = o.getString("contentAr"),
                )
            )
        }

        val kbArr = json.getJSONArray("aiTeacherKb")
        val kb = ArrayList<AiTeacherTopic>(kbArr.length())
        for (i in 0 until kbArr.length()) {
            val o = kbArr.getJSONObject(i)
            val kwJson = o.getJSONArray("keywords")
            val kws = ArrayList<String>(kwJson.length())
            for (k in 0 until kwJson.length()) kws.add(kwJson.getString(k))
            kb.add(
                AiTeacherTopic(
                    keywords = kws,
                    question = o.getString("question"),
                    legalRule = o.getString("legalRule"),
                    practicalAdvice = o.getString("practicalAdvice"),
                )
            )
        }

        return StaticGuidesBundle(terms, lic, vio, kb).also { cachedGuides = it }
    }

    fun defaultAchievements(): List<AchievementEntity> = listOf(
        AchievementEntity("first_quiz", "أول اختبار", "أكمل أول اختبار تدريبي لك في التطبيق", "quiz", 1, 0, 50, false),
        AchievementEntity("first_100_q", "أول 100 سؤال", "أجب عن 100 سؤال مختلف في بنك الأسئلة", "hundred", 100, 0, 150, false),
        AchievementEntity("ten_quizzes", "10 اختبارات مكتملة", "أتمم 10 اختبارات تدريبية أو امتحانات", "ten_exams", 10, 0, 200, false),
        AchievementEntity("perfect_score", "100% في اختبار", "حقق العلامة الكاملة بدون أخطاء في اختبار كامل", "perfect", 1, 0, 250, false),
        AchievementEntity("streak_7", "7 أيام متتالية", "واظب على التعلم لمدة 7 أيام متتالية", "streak7", 7, 0, 200, false),
        AchievementEntity("streak_30", "30 يوماً من التعلم", "حافظ على سلسلة تعلم لمدة 30 يوماً", "streak30", 30, 0, 500, false),
        AchievementEntity("signs_expert", "خبير الإشارات", "أجب بشكل صحيح عن 50 سؤالاً في إشارات المرور", "signs", 50, 0, 180, false),
        AchievementEntity("priority_king", "ملك الأولوية", "أجب بشكل صحيح عن 40 سؤالاً في الأولوية والتقاطعات", "priority", 40, 0, 200, false),
        AchievementEntity("flawless_run", "بدون أخطاء", "أكمل امتحان محاكاة نهائي بنسبة 95% أو أكثر", "flawless", 1, 0, 300, false),
        AchievementEntity("pro_learner", "متعلم محترف", "أكمل دراسة جميع الدروس الـ 24 في مركز التعلم", "lessons", 24, 0, 400, false),
        AchievementEntity("sim_driver", "سائق المحاكي", "أكمل 3 سيناريوهات قيادة بنجاح في المحاكي التفاعلي POV", "simulator", 3, 0, 180, false),
        AchievementEntity("daily_hero", "بطل التحدي اليومي", "أكمل 5 تحديات يومية بنجاح", "daily", 5, 0, 220, false),
    )

    private fun readAssetText(context: Context, fileName: String): String {
        return context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
