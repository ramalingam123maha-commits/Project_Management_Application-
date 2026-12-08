package com.projectflow.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebhookControllerIntegrationTest extends IntegrationTestSupport {

    private static final String SETTINGS =
            "{\"enabled\":true,\"taskKeyPrefix\":\"PF\",\"onOpen\":true,\"onMerge\":true,\"onClose\":true}";

    private record Setup(String token, long projectId, long taskId, String secret) {
    }

    private Setup setup(String provider) throws Exception {
        TestUser pm = registerManager("Pm");
        long projectId = createProject(pm.token(), "Proj");
        long taskId = createTask(pm.token(), projectId, "Do thing", null);
        JsonNode res = json(call(put("/api/projects/" + projectId + "/integrations/" + provider), pm.token(), SETTINGS));
        return new Setup(pm.token(), projectId, taskId, res.get("secret").asText());
    }

    private String hmac(String secret, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    private String taskStatus(Setup s) throws Exception {
        return json(call(get("/api/tasks/" + s.taskId()), s.token(), null)).get("status").asText();
    }

    private String githubBody(String action, boolean merged, long taskId) {
        return "{\"action\":\"" + action + "\",\"repository\":{\"full_name\":\"o/r\"},\"pull_request\":{\"number\":7,"
                + "\"title\":\"Fix PF-" + taskId + "\",\"html_url\":\"https://x/pr/7\",\"merged\":" + merged
                + ",\"body\":\"\",\"head\":{\"ref\":\"feat\"},\"base\":{\"ref\":\"main\"}}}";
    }

    private org.springframework.test.web.servlet.ResultActions github(Setup s, String body, String delivery, String secret) throws Exception {
        var req = post("/api/webhooks/github/" + s.projectId())
                .header("X-GitHub-Event", "pull_request")
                .header("X-GitHub-Delivery", delivery)
                .header("X-Hub-Signature-256", "sha256=" + hmac(secret, body))
                .contentType("application/json").content(body);
        return mvc.perform(req);
    }

    @Test
    void githubOpenedThenMergedMovesTaskAndAddsComments() throws Exception {
        Setup s = setup("github");
        github(s, githubBody("opened", false, s.taskId()), UUID.randomUUID().toString(), s.secret())
                .andExpect(status().isAccepted());
        assertEquals("IN_REVIEW", taskStatus(s));

        github(s, githubBody("closed", true, s.taskId()), UUID.randomUUID().toString(), s.secret())
                .andExpect(status().isAccepted());
        assertEquals("DONE", taskStatus(s));

        JsonNode comments = json(call(get("/api/tasks/" + s.taskId() + "/comments"), s.token(), null));
        assertEquals(2, comments.size());
        assertTrue(comments.get(0).get("author").isNull());
        JsonNode prs = json(call(get("/api/tasks/" + s.taskId() + "/pull-requests"), s.token(), null));
        assertEquals(1, prs.size());
        assertEquals("MERGED", prs.get(0).get("state").asText());
    }

    @Test
    void replayedDeliveryIsIgnored() throws Exception {
        Setup s = setup("github");
        String delivery = UUID.randomUUID().toString();
        String body = githubBody("opened", false, s.taskId());
        github(s, body, delivery, s.secret()).andExpect(status().isAccepted());
        github(s, body, delivery, s.secret()).andExpect(status().isOk());
        assertEquals(1, json(call(get("/api/tasks/" + s.taskId() + "/comments"), s.token(), null)).size());
    }

    @Test
    void badSignatureIsRejectedAndTaskUntouched() throws Exception {
        Setup s = setup("github");
        github(s, githubBody("opened", false, s.taskId()), "d1", "wrong-secret").andExpect(status().isUnauthorized());
        assertEquals("TODO", taskStatus(s));
    }

    @Test
    void closedWithoutMergeSendsReviewTaskBackToInProgress() throws Exception {
        Setup s = setup("github");
        github(s, githubBody("opened", false, s.taskId()), "a", s.secret()).andExpect(status().isAccepted());
        github(s, githubBody("closed", false, s.taskId()), "b", s.secret()).andExpect(status().isAccepted());
        assertEquals("IN_PROGRESS", taskStatus(s));
    }

    @Test
    void doneTaskIsNeverMovedBackwards() throws Exception {
        Setup s = setup("github");
        github(s, githubBody("closed", true, s.taskId()), "a", s.secret()).andExpect(status().isAccepted());
        github(s, githubBody("reopened", false, s.taskId()), "b", s.secret()).andExpect(status().isAccepted());
        assertEquals("DONE", taskStatus(s));
    }

    @Test
    void taskFromAnotherProjectIsNotTouched() throws Exception {
        Setup s = setup("github");
        TestUser other = registerManager("Other");
        long otherProject = createProject(other.token(), "Other");
        long otherTask = createTask(other.token(), otherProject, "Not yours", null);
        github(s, githubBody("opened", false, otherTask), "x", s.secret()).andExpect(status().isAccepted());
        assertEquals("TODO", json(call(get("/api/tasks/" + otherTask), other.token(), null)).get("status").asText());
    }

    @Test
    void gitlabMergeUsesTokenHeader() throws Exception {
        Setup s = setup("gitlab");
        String body = "{\"object_kind\":\"merge_request\",\"project\":{\"path_with_namespace\":\"g/p\"},"
                + "\"object_attributes\":{\"iid\":3,\"title\":\"PF-" + s.taskId() + " change\",\"url\":\"https://gl/3\","
                + "\"action\":\"merge\",\"source_branch\":\"b\",\"target_branch\":\"main\",\"description\":\"\"}}";
        mvc.perform(post("/api/webhooks/gitlab/" + s.projectId()).header("X-Gitlab-Event", "Merge Request Hook")
                .header("X-Gitlab-Token", "nope").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/webhooks/gitlab/" + s.projectId()).header("X-Gitlab-Event", "Merge Request Hook")
                .header("X-Gitlab-Token", s.secret()).contentType("application/json").content(body))
                .andExpect(status().isAccepted());
        assertEquals("DONE", taskStatus(s));
    }

    @Test
    void giteaOpenedUsesBareHexSignature() throws Exception {
        Setup s = setup("gitea");
        String body = githubBody("opened", false, s.taskId());
        mvc.perform(post("/api/webhooks/gitea/" + s.projectId()).header("X-Gitea-Event", "pull_request")
                .header("X-Gitea-Delivery", "g1").header("X-Gitea-Signature", hmac(s.secret(), body))
                .contentType("application/json").content(body)).andExpect(status().isAccepted());
        assertEquals("IN_REVIEW", taskStatus(s));
    }

    @Test
    void bitbucketFulfilledMergesAndIgnoresOtherEvents() throws Exception {
        Setup s = setup("bitbucket");
        String body = "{\"repository\":{\"full_name\":\"w/r\"},\"pullrequest\":{\"id\":5,\"title\":\"PF-" + s.taskId()
                + "\",\"description\":\"\",\"links\":{\"html\":{\"href\":\"https://bb/5\"}},"
                + "\"source\":{\"branch\":{\"name\":\"f\"}},\"destination\":{\"branch\":{\"name\":\"main\"}}}}";
        mvc.perform(post("/api/webhooks/bitbucket/" + s.projectId()).header("X-Event-Key", "repo:push")
                .header("X-Hub-Signature", "sha256=" + hmac(s.secret(), body))
                .contentType("application/json").content(body)).andExpect(status().isOk());
        assertEquals("TODO", taskStatus(s));
        mvc.perform(post("/api/webhooks/bitbucket/" + s.projectId()).header("X-Event-Key", "pullrequest:fulfilled")
                .header("X-Request-UUID", "u1").header("X-Hub-Signature", "sha256=" + hmac(s.secret(), body))
                .contentType("application/json").content(body)).andExpect(status().isAccepted());
        assertEquals("DONE", taskStatus(s));
    }

    @Test
    void disabledOrMissingIntegrationIs404() throws Exception {
        Setup s = setup("github");
        call(put("/api/projects/" + s.projectId() + "/integrations/github"), s.token(),
                SETTINGS.replace("\"enabled\":true", "\"enabled\":false")).andExpect(status().isOk());
        github(s, githubBody("opened", false, s.taskId()), "d", s.secret()).andExpect(status().isNotFound());
        mvc.perform(post("/api/webhooks/gitea/" + s.projectId()).contentType("application/json").content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void managementIsRestrictedAndSecretShownOnce() throws Exception {
        Setup s = setup("github");
        TestUser outsider = registerManager("Outsider");
        call(get("/api/projects/" + s.projectId() + "/integrations"), outsider.token(), null).andExpect(status().isNotFound());
        call(put("/api/projects/" + s.projectId() + "/integrations/github"), null, SETTINGS).andExpect(status().isUnauthorized());

        JsonNode list = json(call(get("/api/projects/" + s.projectId() + "/integrations"), s.token(), null));
        assertEquals(1, list.size());
        assertTrue(list.get(0).get("secret").isNull());

        JsonNode rotated = json(call(post("/api/projects/" + s.projectId() + "/integrations/github/rotate-secret"), s.token(), null));
        assertFalse(rotated.get("secret").asText().equals(s.secret()));
        github(s, githubBody("opened", false, s.taskId()), "old", s.secret()).andExpect(status().isUnauthorized());

        call(delete("/api/projects/" + s.projectId() + "/integrations/github"), s.token(), null).andExpect(status().isNoContent());
    }
}
