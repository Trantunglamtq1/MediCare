package com.medicare;

import com.medicare.bootstrap.MedicareApplication;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.*;

class FoundationHttpTests {
    @TempDir Path temp;

    private ServletWebServerApplicationContext start(Path path) {
        return (ServletWebServerApplicationContext) new SpringApplicationBuilder(MedicareApplication.class)
                .run("--server.port=0", "--medicare.database-path=" + path,
                        "--spring.main.banner-mode=off", "--logging.level.root=WARN");
    }

    private HttpResponse<String> get(ServletWebServerApplicationContext app, String endpoint) throws Exception {
        try(var client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.getWebServer().getPort() + endpoint))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test void realHttpHealthAndRestartExposeNoDetailsAndNeverSeedPatients() throws Exception {
        Path path=temp.resolve("http.sqlite");
        for(int startup=0;startup<2;startup++) {
            try(var app=start(path)) {
                var response=get(app,"/actuator/health");
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.body()).isEqualTo("{\"status\":\"UP\"}");
                assertThat(get(app,"/actuator/env").statusCode()).isEqualTo(401);
                assertThat(get(app,"/api/v1/auth/me").statusCode()).isEqualTo(401);
                var source=app.getBean(DataSource.class);
                try(var db=source.getConnection();var st=db.createStatement();var rows=st.executeQuery("SELECT COUNT(*) FROM patients")) {
                    assertThat(rows.next()).isTrue();assertThat(rows.getLong(1)).isZero();
                }
                if(startup==1) {
                    app.getBean(HikariDataSource.class).close();
                    var down=get(app,"/actuator/health");
                    assertThat(down.statusCode()).isEqualTo(503);
                    assertThat(down.body()).isEqualTo("{\"status\":\"DOWN\"}");
                }
            }
        }
    }
}
