FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY lib/ ./lib/
COPY src/ ./src/
# Test classes import JUnit, so the JUnit jar must be on the compile classpath.
RUN mkdir -p out && javac -cp lib/junit-platform-console-standalone-6.1.3.jar -d out src/*.java
CMD ["java", "-cp", "out", "Main"]
