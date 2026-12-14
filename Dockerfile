# Builds and runs the OOP Shop web version, for hosting services such as Render.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY src ./src
RUN mkdir out \
 && javac -d out $(find src -name '*.java') \
 && cp src/com/shop/web/*.css src/com/shop/web/*.js src/com/shop/web/*.png out/com/shop/web/

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/out ./out
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "out", "com.shop.web.WebApp"]
