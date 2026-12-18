package i4platform

enum Platform {
    WINDOWS('.exe'),
    UNIX('')

    static final Platform CURRENT = System.getProperty('os.name').toLowerCase().contains('win') ? WINDOWS : UNIX

    String suffix

    Platform(String suffix) {
        this.suffix = suffix
    }
}