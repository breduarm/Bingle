plugins {
    id("bingle.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:database"))
        }
        commonTest.dependencies {
            implementation(project(":core:database-testing"))
        }
    }
}
