package com.nero.musicinterface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayersTest {
  private fun pick(vararg pkgs: String, playing: Set<String> = emptySet()) =
    Players.pickPreferred(pkgs.toList(), { it }, isPlaying = { it in playing })

  @Test fun `prefiere ReVanced aunque YT Music oficial vaya antes`() =
    assertEquals("app.revanced.android.apps.youtube.music",
      pick("com.google.android.apps.youtube.music", "app.revanced.android.apps.youtube.music"))

  @Test fun `en pausa, YT Music antes que Spotify`() =
    assertEquals("com.google.android.apps.youtube.music", pick("com.spotify.music", "com.google.android.apps.youtube.music"))

  @Test fun `manda la que suena aunque no sea preferida`() =
    assertEquals("com.deezer.android.app",
      pick("app.revanced.android.apps.youtube.music", "com.deezer.android.app", playing = setOf("com.deezer.android.app")))

  @Test fun `vale cualquier app de musica`() = assertEquals("com.apple.android.music", pick("com.apple.android.music"))

  @Test fun `ignora llamadas, bluetooth y esta app`() =
    assertNull(pick("com.android.server.telecom", "com.android.bluetooth", "com.nero.musicinterface"))

  @Test fun `lista vacia`() = assertNull(pick())
}
