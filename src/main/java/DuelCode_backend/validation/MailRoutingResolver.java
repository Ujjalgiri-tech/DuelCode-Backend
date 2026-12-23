package DuelCode_backend.validation;

/** Checks whether a domain publishes mail routing records (MX or A/AAAA). */
public interface MailRoutingResolver {
    boolean hasValidMailRouting(String domain);
}
