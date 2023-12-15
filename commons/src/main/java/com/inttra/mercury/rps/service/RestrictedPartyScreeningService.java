package com.inttra.mercury.rps.service;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.inttra.mercury.config.ServiceDefinition;
import com.inttra.mercury.rps.model.PartnerInboundRequest;
import com.inttra.mercury.rps.model.PartnerOutboundResponse;
import io.dropwizard.client.JerseyClientBuilder;
import io.dropwizard.client.JerseyClientConfiguration;
import io.dropwizard.core.setup.Environment;
import lombok.extern.slf4j.Slf4j;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import java.io.StringWriter;

@Slf4j
@Singleton
public class RestrictedPartyScreeningService {

    private final ServiceDefinition rpsServiceDefinition;
    private final Client client;

    @Inject
    public RestrictedPartyScreeningService(final ServiceDefinition rpsServiceDefinition,
                                           Environment environment,
                                           final JerseyClientConfiguration jerseyClientConfiguration) {
        this.rpsServiceDefinition = rpsServiceDefinition;

        HttpAuthenticationFeature feature = HttpAuthenticationFeature.basicBuilder()
                .nonPreemptive()
                .credentials(rpsServiceDefinition.getClientId(), rpsServiceDefinition.getClientSecret())
                .build();

        this.client = new JerseyClientBuilder(environment)
                .using(jerseyClientConfiguration)
                .build(String.format("%s-RPS", environment.getName()));
        this.client.register(feature);
    }

    public PartnerOutboundResponse screenParty(PartnerInboundRequest inbound) {
        String inbound_Xml = buildInboundXml(inbound);
        try {
            long startTime = System.currentTimeMillis();
            Response response = this.client
                    .target(rpsServiceDefinition.getUri())
                    .request()
                    .post(Entity.entity(inbound_Xml, MediaType.APPLICATION_XML_TYPE));

            log.info(String.format("Time taken to screen partnerId %s is %s ms", inbound.getPartner_Id(), System.currentTimeMillis() - startTime));
            return parseResponse(response);
        }
        catch(Exception ex) {
            log.error("Error during RPS call: ", ex);
            throw new RuntimeException(ex);
        }

    }

    public static String buildInboundXml(PartnerInboundRequest inbound) {
        try {
            JAXBContext jaxbContext = JAXBContext.newInstance(PartnerInboundRequest.class);
            Marshaller jaxbMarshaller = jaxbContext.createMarshaller();
            jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            StringWriter sw = new StringWriter();

            //Write XML to StringWriter
            jaxbMarshaller.marshal(inbound, sw);
            return sw.toString();
        } catch (Exception e) {
            log.error("Error while generating Xml request: ", e);
            throw new BadRequestException(e);
        }
    }

    private PartnerOutboundResponse parseResponse(Response response) {
        try {
            if(Response.Status.OK.getStatusCode() == response.getStatus()) {
                return response.readEntity(PartnerOutboundResponse.class);
            }
            else {
                String error = String.format("Error: During RPS API Call.. ResponseCode %s , Message : %s", response.getStatusInfo().getStatusCode(), response.getStatusInfo().getReasonPhrase());
                throw new ProcessingException(error);
            }
        }
        catch (Exception ex) {
            log.error("RPS response parsing error: response received:  " + response.readEntity(String.class), ex);
            throw new ProcessingException(ex);
        }
    }
}
