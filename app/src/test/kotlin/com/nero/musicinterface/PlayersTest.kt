package com.nero.musicinterface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayersTest {
  private fun pick(vararg pkgs: String) = Players.pickPreferred(pkgs.toList()) { it }

  @Test fun `elige ReVanced Music`() =
    assertEquals("app.revanced.android.apps.youtube.music",
      pick("com.spotify.music", "app.revanced.android.apps.youtube.music"))

  @Test fun `prefiere ReVanced aunque YT Music oficial vaya antes`() =
    assertEquals("app.revanced.android.apps.youtube.music",
      pick("com.google.android.apps.youtube.music", "app.revanced.android.apps.youtube.music"))

  @Test fun `usa YT Music oficial si no hay ReVanced`() =
    assertEquals("com.google.android.apps.youtube.music",
      pick("com.spotify.music", "com.google.android.apps.youtube.music"))

  @Test fun `ignora otros reproductores`() = assertNull(pick("com.spotify.music", "com.android.server.telecom"))

  @Test fun `lista vacia`() = assertNull(pick())
}
