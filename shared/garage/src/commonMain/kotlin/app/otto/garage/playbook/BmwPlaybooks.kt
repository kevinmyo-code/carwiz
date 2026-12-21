package app.otto.garage.playbook

internal val BMW_PLAYBOOKS: List<CodePlaybook> = BMW_ENGINE_PLAYBOOKS + BMW_EMISSIONS_PLAYBOOKS

internal fun List<CodePlaybook>.playbookFor(code: String): CodePlaybook {
    val wanted = codes(code).single()
    return first { wanted in it.codes }
}
