package DuelCode_backend.validation;

import org.springframework.stereotype.Component;

import javax.naming.Context;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.util.Hashtable;

/**
 * DNS mail-routing check using the JDK JNDI DNS provider (no extra dependency).
 * Accepts a domain with at least one real MX host, or A/AAAA records when no
 * MX record exists. A null MX ("0 .") is rejected. VRFY is never used.
 */
@Component
public class DnsMailRoutingResolver implements MailRoutingResolver {

    @Override
    public boolean hasValidMailRouting(String domain) {
        if (domain == null || domain.isBlank()) return false;
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
        env.put("com.sun.jndi.dns.timeout.initial", "3000");
        env.put("com.sun.jndi.dns.timeout.retries", "1");
        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            Attributes mxAttrs = ctx.getAttributes("dns:/" + domain, new String[]{"MX"});
            Attribute mx = mxAttrs.get("MX");
            if (mx != null) {
                for (int i = 0; i < mx.size(); i++) {
                    String record = String.valueOf(mx.get(i)).trim();
                    String host = record.endsWith(".") ? record.substring(0, record.length() - 1).trim() : record;
                    // MX record is "<preference> <host>"; host "." (empty after stripping) is a null MX.
                    int space = host.lastIndexOf(' ');
                    String target = space >= 0 ? host.substring(space + 1).trim() : host;
                    if (!target.isEmpty() && !target.equals(".")) {
                        return true;
                    }
                }
                // Domain publishes only a null MX (RFC 7505): explicitly refuses mail.
                return false;
            }
            Attributes aAttrs = ctx.getAttributes("dns:/" + domain, new String[]{"A", "AAAA"});
            Attribute a = aAttrs.get("A");
            Attribute aaaa = aAttrs.get("AAAA");
            return (a != null && a.size() > 0) || (aaaa != null && aaaa.size() > 0);
        } catch (NamingException ex) {
            return false;
        } finally {
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (NamingException ignored) {
                    // close best-effort
                }
            }
        }
    }
}
