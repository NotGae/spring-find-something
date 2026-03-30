# 1. 사용할 베이스 이미지 (가볍고 빠른 Alpine Linux 기반의 Java 17 이미지)
FROM eclipse-temurin:17-jdk-alpine

# 2. 도커 컨테이너 내부의 작업 디렉토리 설정
WORKDIR /app

# 3. 빌드된 JAR 파일의 위치를 변수로 설정
ARG JAR_FILE=build/libs/*.jar

# 4. 호스트(내 PC)의 JAR 파일을 도커 컨테이너 내부로 복사
COPY ${JAR_FILE} app.jar

# 5. 외부로 노출할 포트
EXPOSE 8080

# 6. 도커 컨테이너가 켜질 때 실행할 명령어 (java -jar app.jar)
ENTRYPOINT ["java", "-jar", "app.jar"]