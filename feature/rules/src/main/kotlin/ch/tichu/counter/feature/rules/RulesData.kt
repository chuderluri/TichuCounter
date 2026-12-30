package ch.tichu.counter.feature.rules

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

internal enum class RulesTab(@StringRes val titleRes: Int) {
    COMBINATIONS(R.string.feature_rules_tab_combinations),
    FLOW(R.string.feature_rules_tab_flow),
    POINTS(R.string.feature_rules_tab_points),
}

internal data class RuleItem(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    @DrawableRes val cardGroups: List<List<Int>> = emptyList(),
)

internal data class FlowPhase(
    @StringRes val titleRes: Int,
    val steps: List<RuleItem>,
)

internal data class CallItem(
    @StringRes val titleRes: Int,
    @StringRes val whenRes: Int,
    @StringRes val madeRes: Int,
    @StringRes val lostRes: Int,
)

internal data class PointItem(
    @StringRes val titleRes: Int,
    @StringRes val valueRes: Int,
    @DrawableRes val card: Int? = null,
)

internal val combinationExamples = listOf(
    RuleItem(
        R.string.feature_rules_single_title,
        R.string.feature_rules_single_desc,
        listOf(listOf(R.drawable.feature_rules_card_red_7)),
    ),
    RuleItem(
        R.string.feature_rules_pair_title,
        R.string.feature_rules_pair_desc,
        listOf(listOf(R.drawable.feature_rules_card_red_9, R.drawable.feature_rules_card_black_9)),
    ),
    RuleItem(
        R.string.feature_rules_pair_run_title,
        R.string.feature_rules_pair_run_desc,
        listOf(
            listOf(R.drawable.feature_rules_card_red_6, R.drawable.feature_rules_card_green_6),
            listOf(R.drawable.feature_rules_card_blue_7, R.drawable.feature_rules_card_black_7),
        ),
    ),
    RuleItem(
        R.string.feature_rules_triple_title,
        R.string.feature_rules_triple_desc,
        listOf(
            listOf(
                R.drawable.feature_rules_card_green_k,
                R.drawable.feature_rules_card_red_k,
                R.drawable.feature_rules_card_black_k,
            ),
        ),
    ),
    RuleItem(
        R.string.feature_rules_full_house_title,
        R.string.feature_rules_full_house_desc,
        listOf(
            listOf(
                R.drawable.feature_rules_card_black_8,
                R.drawable.feature_rules_card_red_8,
                R.drawable.feature_rules_card_blue_8,
            ),
            listOf(R.drawable.feature_rules_card_red_5, R.drawable.feature_rules_card_green_5),
        ),
    ),
    RuleItem(
        R.string.feature_rules_straight_title,
        R.string.feature_rules_straight_desc,
        listOf(
            listOf(
                R.drawable.feature_rules_card_red_5,
                R.drawable.feature_rules_card_green_6,
                R.drawable.feature_rules_card_blue_7,
                R.drawable.feature_rules_card_black_8,
                R.drawable.feature_rules_card_red_9,
            ),
        ),
    ),
    RuleItem(
        R.string.feature_rules_bomb_title,
        R.string.feature_rules_bomb_desc,
        listOf(
            listOf(
                R.drawable.feature_rules_card_blue_4,
                R.drawable.feature_rules_card_red_4,
                R.drawable.feature_rules_card_green_4,
                R.drawable.feature_rules_card_black_4,
            ),
        ),
    ),
    RuleItem(
        R.string.feature_rules_straight_bomb_title,
        R.string.feature_rules_straight_bomb_desc,
        listOf(
            listOf(
                R.drawable.feature_rules_card_red_5,
                R.drawable.feature_rules_card_red_6,
                R.drawable.feature_rules_card_red_7,
                R.drawable.feature_rules_card_red_8,
                R.drawable.feature_rules_card_red_9,
            ),
        ),
    ),
)

internal val specialCards = listOf(
    RuleItem(
        R.string.feature_rules_mahjong_title,
        R.string.feature_rules_mahjong_desc,
        listOf(listOf(R.drawable.feature_rules_card_mahjong)),
    ),
    RuleItem(
        R.string.feature_rules_dog_title,
        R.string.feature_rules_dog_desc,
        listOf(listOf(R.drawable.feature_rules_card_dogs)),
    ),
    RuleItem(
        R.string.feature_rules_phoenix_title,
        R.string.feature_rules_phoenix_desc,
        listOf(listOf(R.drawable.feature_rules_card_phoenix)),
    ),
    RuleItem(
        R.string.feature_rules_dragon_title,
        R.string.feature_rules_dragon_desc,
        listOf(listOf(R.drawable.feature_rules_card_dragon)),
    ),
)

internal val flowPhases = listOf(
    FlowPhase(
        R.string.feature_rules_phase_before_play,
        listOf(
            RuleItem(R.string.feature_rules_flow_deal_title, R.string.feature_rules_flow_deal_desc),
            RuleItem(R.string.feature_rules_flow_exchange_title, R.string.feature_rules_flow_exchange_desc),
            RuleItem(R.string.feature_rules_flow_tichu_title, R.string.feature_rules_flow_tichu_desc),
        ),
    ),
    FlowPhase(
        R.string.feature_rules_phase_playing,
        listOf(
            RuleItem(R.string.feature_rules_flow_lead_title, R.string.feature_rules_flow_lead_desc),
            RuleItem(R.string.feature_rules_flow_out_title, R.string.feature_rules_flow_out_desc),
        ),
    ),
    FlowPhase(
        R.string.feature_rules_phase_scoring,
        listOf(
            RuleItem(R.string.feature_rules_flow_score_title, R.string.feature_rules_flow_score_desc),
            RuleItem(R.string.feature_rules_flow_end_title, R.string.feature_rules_flow_end_desc),
        ),
    ),
)

internal val callItems = listOf(
    CallItem(
        R.string.feature_rules_small_title,
        R.string.feature_rules_small_when,
        R.string.feature_rules_small_made,
        R.string.feature_rules_small_lost,
    ),
    CallItem(
        R.string.feature_rules_grand_title,
        R.string.feature_rules_grand_when,
        R.string.feature_rules_grand_made,
        R.string.feature_rules_grand_lost,
    ),
)

internal val pointItems = listOf(
    PointItem(
        R.string.feature_rules_points_five_title,
        R.string.feature_rules_points_five_value,
        R.drawable.feature_rules_card_red_5,
    ),
    PointItem(
        R.string.feature_rules_points_ten_title,
        R.string.feature_rules_points_ten_value,
        R.drawable.feature_rules_card_red_10,
    ),
    PointItem(
        R.string.feature_rules_points_king_title,
        R.string.feature_rules_points_king_value,
        R.drawable.feature_rules_card_red_k,
    ),
    PointItem(
        R.string.feature_rules_points_dragon_title,
        R.string.feature_rules_points_dragon_value,
        R.drawable.feature_rules_card_dragon,
    ),
    PointItem(
        R.string.feature_rules_points_phoenix_title,
        R.string.feature_rules_points_phoenix_value,
        R.drawable.feature_rules_card_phoenix,
    ),
    PointItem(
        R.string.feature_rules_points_other_title,
        R.string.feature_rules_points_other_value,
    ),
)
