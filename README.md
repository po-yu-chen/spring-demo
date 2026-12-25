# spring-demo

乾淨的 Spring Boot 4.2 起始專案（Java 21、Maven）。

## 需求

- JDK 21 以上（例如 [Eclipse Temurin](https://adoptium.net/)）
- 不需要另外安裝 Maven，專案內附 Maven Wrapper（`mvnw` / `mvnw.cmd`）

## 執行

```powershell
.\mvnw.cmd spring-boot:run
```

啟動後服務位於 http://localhost:8080 。目前沒有任何端點，所以開啟首頁會看到 404，這是正常的。

## 測試

```powershell
.\mvnw.cmd test
```
