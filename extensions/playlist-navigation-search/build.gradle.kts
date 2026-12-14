extension {
    name = "extensions/playlist-navigation-search.mpe"
}

android {
    namespace = "app.viiktr.extension"
}

dependencies {
    // Provided by Morphe at runtime in the patched application.
    compileOnly(libs.morphe.extensions.library)
}
