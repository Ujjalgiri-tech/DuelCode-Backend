package DuelCode_Backend.judge0;

import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0SubmissionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class Judge0ClientTest {

    private Judge0Client clientWithMockServer(MockRestServiceServer[] serverOut, Judge0Properties props) {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://judge0.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        serverOut[0] = server;
        return new Judge0Client(props, builder.build());
    }

    @Test
    void createSubmissionReturnsToken() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        Judge0Client client = clientWithMockServer(holder, new Judge0Properties());
        MockRestServiceServer server = holder[0];

        server.expect(requestTo("http://judge0.test/submissions?base64_encoded=false&wait=false"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andRespond(withSuccess("{\"token\":\"abc123\"}", MediaType.APPLICATION_JSON));

        String token = client.createSubmission(Judge0SubmissionRequest.builder()
            .sourceCode("print(1)").languageId(71).stdin("").build());
        assertEquals("abc123", token);
        server.verify();
    }

    @Test
    void getSubmissionParsesResult() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        Judge0Client client = clientWithMockServer(holder, new Judge0Properties());
        MockRestServiceServer server = holder[0];

        server.expect(requestTo("http://judge0.test/submissions/abc123?base64_encoded=false&fields=*"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""
                {"token":"abc123","stdout":"42","stderr":null,"compile_output":null,
                 "time":"0.01","memory":1024,"status":{"id":3,"description":"Accepted"},"language_id":71}
                """, MediaType.APPLICATION_JSON));

        var resp = client.getSubmission("abc123");
        assertEquals("42", resp.getStdout());
        assertEquals(3, resp.getStatus().getId());
        assertEquals(1024, resp.getMemory());
        server.verify();
    }

    @Test
    void httpErrorWrappedInJudge0Exception() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        Judge0Client client = clientWithMockServer(holder, new Judge0Properties());
        holder[0].expect(requestTo("http://judge0.test/submissions?base64_encoded=false&wait=false"))
            .andRespond(withServerError());
        assertThrows(Judge0Exception.class, () -> client.createSubmission(Judge0SubmissionRequest.builder().build()));
    }

    @Test
    void missingTokenWrappedInJudge0Exception() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        Judge0Client client = clientWithMockServer(holder, new Judge0Properties());
        holder[0].expect(requestTo("http://judge0.test/submissions?base64_encoded=false&wait=false"))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThrows(Judge0Exception.class, () -> client.createSubmission(Judge0SubmissionRequest.builder().build()));
    }

    @Test
    void getLanguages() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        Judge0Client client = clientWithMockServer(holder, new Judge0Properties());
        holder[0].expect(requestTo("http://judge0.test/languages"))
            .andRespond(withSuccess("[{\"id\":71,\"name\":\"Python\"},{\"id\":62,\"name\":\"Java\"}]", MediaType.APPLICATION_JSON));
        var langs = client.getLanguages();
        assertEquals(2, langs.size());
    }
}
