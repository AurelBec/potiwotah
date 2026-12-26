package io.github.aurelbec.potiwotah.domain

/** La version publique suit toujours le calendrier réel. */
object SceneSimulation {
    val Automatic = this
    val stored: String? = null
    fun fromStored(value: String?) = this
    fun applyTo(current: Ambience) = current
}
