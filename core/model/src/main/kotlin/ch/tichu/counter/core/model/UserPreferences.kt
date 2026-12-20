package ch.tichu.counter.core.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultTargetScore: Int = RuleSet.DEFAULT.targetScore,
    val onboardingDone: Boolean = false,
    val activeGroupId: GroupId? = null,
) {
    fun defaultRuleSet(): RuleSet = RuleSet.DEFAULT.copy(targetScore = defaultTargetScore)
}
