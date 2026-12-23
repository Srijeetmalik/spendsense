# R8 rules for the release build.
#
# SpendSense uses only AndroidX / Jetpack Compose / Kotlin coroutines and a plain
# SQLiteOpenHelper, all of which ship their own consumer rules, so no extra keep rules are
# needed today. Add app-specific rules here if reflection or serialization is introduced.
