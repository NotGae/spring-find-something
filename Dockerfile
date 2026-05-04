# ==========================================
# 1단계: 빌드 (Builder) 단계 - 의존성 캐싱 적용
# ==========================================
FROM eclipse-temurin:17-jdk AS builder
WORKDIR /build

# 1. 의존성(라이브러리) 설정 파일들만 먼저 복사 (package.json 복사와 동일)
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle

# 2. 실행 권한 부여 및 의존성 다운로드 (npm install과 동일)
# 소스코드를 복사하기 전에 실행하므로, build.gradle이 변하지 않으면 이 단계는 캐싱(통과)됩니다.
RUN chmod +x ./gradlew
RUN ./gradlew dependencies --no-daemon

# 3. 그제서야 실제 소스 코드 복사
COPY src ./src

# 4. 도커 내부에서 애플리케이션 빌드 (.jar 파일 생성)
RUN ./gradlew bootJar --no-daemon


# ==========================================
# 2단계: 실행 (Runtime) 단계 - 가볍게 유지
# ==========================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# 5. builder(1단계)에서 성공적으로 만들어진 .jar 파일만 쏙 빼와서 복사
COPY --from=builder /build/build/libs/*SNAPSHOT.jar app.jar

# 6. 실행
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]