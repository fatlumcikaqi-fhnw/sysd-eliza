// Copyright 2020 Mani Sarkar

// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at

//    http://www.apache.org/licenses/LICENSE-2.0

// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.

// See the License for the specific language governing permissions and
// limitations under the License.

package ch.fhnw.simplechatbot;



import io.micrometer.core.annotation.Timed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.jboss.logging.Logger;
import io.micrometer.core.instrument.MeterRegistry;


@Path("/")
public class ChatResource {
    private static final String COMPUTER_NAME = "Eliza";

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    ChatGenerator chatGenerator;

    @Inject
    MeterRegistry registry;

    @Inject
    ChatLog chatLog;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    @Path("/message/{message_to_eliza}")
    @Timed
    public String message(String message_to_eliza) {
        try {
            if (message_to_eliza != null) {
                LOG.info("Other world: " + message_to_eliza);
                String response_from_eliza = chatGenerator.getAnswer(message_to_eliza);
                LOG.info(COMPUTER_NAME + ": " + response_from_eliza);
                chatLog.append(message_to_eliza, response_from_eliza);
                registry.counter("chat_message_total", "successful", "true").increment();
                return response_from_eliza;
            } else {
                registry.counter("chat_message_total", "successful", "false").increment();
                return "<No message passed>";
            }
        }catch (Exception e) {
            registry.counter("chat_message_total", "successful", "false").increment();
            LOG.error("Exception thrown with input: "+message_to_eliza);
            LOG.error(e.getMessage());
            return "<No message passed>";
        }
    }
}
