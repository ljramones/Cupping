# Third-party software

Apache Maven Wrapper 3.2.0 provides the launchers and wrapper JAR. The wrapper verifies the Maven 3.9.4 distribution using the SHA-256 in its properties. Wrapper JAR SHA-256 is `e63a53cfb9c4d291ebe3c2b0edacb7622bbc480326beaa5a0456e412f52f066a`. Both projects use Apache License 2.0. The wrapper JAR carries its license and notice in META-INF.

Jackson databind, core and annotations 2.17.2 are runtime dependencies under Apache License 2.0. Preserve their JAR license and notice files when packaging. JUnit Jupiter 5.11.0 is test-only under EPL 2.0. GGUF Radar 0.2.0 is an independent comparison tool. Cupping implements its own checks.

The repository has no declared project license. External distribution requires the owner's license decision.
