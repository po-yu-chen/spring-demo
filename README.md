# spring-demo

乾淨的 Spring Boot 4.2 起始專案（Java 21、Maven）。

## 需求

- JDK 21 以上（例如 [Eclipse Temurin](https://adoptium.net/)）
- 不需要另外安裝 Maven，專案內附 Maven Wrapper（`mvnw` / `mvnw.cmd`）

## 資料庫設定

預設連線到 `localhost:32768` 的 PostgreSQL，使用者與資料庫皆為 `postgres`（可用環境變數 `DB_URL`、`DB_USERNAME` 覆寫）。

密碼不進版控。請在專案根目錄建立 `application-local.properties`（已被 git 忽略），或設定環境變數 `DB_PASSWORD`：

```properties
DB_PASSWORD=你的密碼
```

## 執行

```powershell
.\mvnw.cmd spring-boot:run
```

啟動後服務位於 http://localhost:8080 。目前沒有任何端點，所以開啟首頁會看到 404，這是正常的。

## 測試

```powershell
.\mvnw.cmd test
```
