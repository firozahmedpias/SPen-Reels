package com.spenreels

/** Add a new action here, then handle it in PenService.run(). */
enum class Action(val title: String) {
    NEXT("Next reel (swipe up)"),
    PREVIOUS("Previous reel (swipe down)"),
    LIKE("Like (double tap)"),
    PAUSE("Pause / play (tap)"),
    SWIPE_LEFT("Swipe left"),
    SWIPE_RIGHT("Swipe right"),
    BACK("Back"),
    HOME("Home"),
    SCREENSHOT("Screenshot"),
    NONE("Do nothing")
}
