rootProject.name = "scaffale"

// La libreria dei giorni di chiusura del Comune si costruisce insieme ad api, dai sorgenti nel
// repository: Gradle la usa al posto della dipendenza it.valleverde:closing-days.
includeBuild("closing-days")
