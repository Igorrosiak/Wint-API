package com.wint.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.shared.storage.ObjectStorage;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import com.wint.user.application.AvatarJanitor;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class AvatarIntegrationTest extends IntegrationTest {

  @Autowired
  ObjectStorage storage;

  @Autowired
  AvatarJanitor janitor;

  @Test
  void uploadedPhotoIsSquaredResizedAndServedWithLongCaching() throws Exception {
    Session ada = users().signUp();

    String url = avatarUrlOf(upload(ada, image("png", 1200, 800)).andExpect(status().isOk()));

    var served = mvc.perform(get(url))
      .andExpect(status().isOk())
      .andExpect(header().string("Content-Type", "image/png"))
      .andExpect(header().string("Cache-Control", containsString("immutable")))
      .andReturn().getResponse().getContentAsByteArray();
    BufferedImage avatar = ImageIO.read(new ByteArrayInputStream(served));
    assertThat(avatar.getWidth()).isEqualTo(400);
    assertThat(avatar.getHeight()).isEqualTo(400);
    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(jsonPath("$.avatarUrl").value(url));
  }

  @Test
  void filesThatAreNotJpegOrPngAreRejected() throws Exception {
    Session ada = users().signUp();

    upload(ada, "<svg onload=alert(1)>".getBytes())
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.detail").value("Upload a JPEG or PNG image"));
  }

  @Test
  void replacingOrRemovingThePhotoDeletesTheOldObject() throws Exception {
    Session ada = users().signUp();
    String first = avatarUrlOf(upload(ada, image("jpeg", 300, 300)));

    String second = avatarUrlOf(upload(ada, image("jpeg", 500, 500)));
    assertThat(second).isNotEqualTo(first);
    mvc.perform(get(first)).andExpect(status().isNotFound());

    mvc.perform(delete("/api/v1/users/me/avatar").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.avatarUrl").doesNotExist());
    mvc.perform(get(second)).andExpect(status().isNotFound());
  }

  @Test
  void unreferencedPhotosAreCleanedUpButReferencedAndRecentOnesStay() throws Exception {
    Session ada = users().signUp();
    String inUse = avatarUrlOf(upload(ada, image("png", 300, 300)));
    String orphanKey = "avatars/" + ada.id() + "/left-behind.png";
    storage.put(orphanKey, image("png", 10, 10), "image/png");

    assertThat(janitor.deleteOrphansOlderThan(Duration.ofHours(1))).isZero(); // too recent to judge
    assertThat(janitor.deleteOrphansOlderThan(Duration.ofSeconds(-5))).isPositive();

    assertThat(storage.get(orphanKey)).isEmpty();
    mvc.perform(get(inUse)).andExpect(status().isOk());
  }

  @Test
  void onlyPublicMediaIsServed() throws Exception {
    mvc.perform(get("/api/v1/media/private/secret.txt")).andExpect(status().isNotFound());
    // Path traversal never reaches the controller: Spring Security's firewall rejects it.
    mvc.perform(get("/api/v1/media/avatars/../private/secret.txt")).andExpect(status().isBadRequest());
  }

  private ResultActions upload(Session user, byte[] content) throws Exception {
    var file = new MockMultipartFile("file", "photo", "image/png", content);
    return mvc.perform(multipart(HttpMethod.PUT, "/api/v1/users/me/avatar").file(file)
      .header("Authorization", user.bearer()));
  }

  private static String avatarUrlOf(ResultActions result) throws Exception {
    return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.avatarUrl");
  }

  private static byte[] image(String format, int width, int height) throws Exception {
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    var output = new ByteArrayOutputStream();
    ImageIO.write(image, format, output);
    return output.toByteArray();
  }
}
