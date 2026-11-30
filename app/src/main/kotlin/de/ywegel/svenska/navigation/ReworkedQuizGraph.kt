package de.ywegel.svenska.navigation

import com.ramcosta.composedestinations.annotation.NavGraph
import de.ywegel.svenska.navigation.transitions.TemporaryHierarchicalTransitionStyle

/** The FSRS quiz: a start screen and one run screen that draws every card of a session as a state. */
@NavGraph<SvenskaGraph>(
    defaultTransitions = TemporaryHierarchicalTransitionStyle::class,
)
annotation class ReworkedQuizGraph
