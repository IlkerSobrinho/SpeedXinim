package com.speedxinim.app

/**
 * Configuração central do SpeedXinim.
 */
object AppConfig {
    const val GITHUB_OWNER = "IlkerSobrinho"
    const val GITHUB_REPO = "SpeedXinim"

    val REPO_URL: String
        get() = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"

    val LATEST_RELEASE_API: String
        get() = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    val RELEASES_PAGE_URL: String
        get() = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
}
