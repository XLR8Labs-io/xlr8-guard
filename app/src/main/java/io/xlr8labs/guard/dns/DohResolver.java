package io.xlr8labs.guard.dns;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Resolves host names with DNS over HTTPS (RFC 8484), caching answers for as long as they say they stay valid.
 */
final class DohResolver
{
    private static final String MEDIA_TYPE = "application/dns-message";
    private static final int TIMEOUT_MS = 5000;
    private static final int MAX_MESSAGE_SIZE = 65535;
    private static final int CACHE_SIZE = 256;
    private static final long MIN_TTL_SECONDS = 30;
    private static final long MAX_TTL_SECONDS = 3600;
    // How long a name that does not resolve stays unresolved before it is asked about again
    private static final long NEGATIVE_TTL_SECONDS = 60;
    // How long lookups skip the provider after it fails, so an unreachable one does not add a timeout to each lookup
    private static final long RETRY_AFTER_SECONDS = 30;

    private final URL url;
    private volatile long retryAt = System.nanoTime();

    private final Map<String, Cached> cache = new LinkedHashMap<String, Cached>(16, 0.75f, true)
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Cached> eldest)
        {
            return size() > CACHE_SIZE;
        }
    };

    DohResolver(URL url)
    {
        this.url = url;
    }

    String providerHost()
    {
        // Compared with lookups, which are lower-cased; a custom address keeps the case it was typed in
        return url.getHost().toLowerCase(Locale.ROOT);
    }

    /**
     * @return the host's addresses, IPv4 first
     * @throws UnknownHostException if the name does not exist or the provider blocks it
     * @throws IOException          if the provider could not be asked or gave an unusable answer
     */
    InetAddress[] resolve(String host) throws IOException
    {
        String key = host.toLowerCase(Locale.ROOT);
        long now = System.nanoTime();

        Cached cached;
        synchronized (cache)
        {
            cached = cache.get(key);
        }
        if (cached != null && cached.expiresAt - now > 0)
            return cached.addresses(host);

        if (retryAt - now > 0)
            throw new IOException("DNS provider failed recently");

        DnsMessage.Answer ipv4 = exchange(DnsMessage.query(host, DnsMessage.TYPE_A), DnsMessage.TYPE_A);
        DnsMessage.Answer ipv6 = ipv4.nameError ? ipv4 : exchange(DnsMessage.query(host, DnsMessage.TYPE_AAAA), DnsMessage.TYPE_AAAA);

        List<InetAddress> addresses = new ArrayList<>();
        long ttl = MAX_TTL_SECONDS;
        for (DnsMessage.Answer answer : new DnsMessage.Answer[]{ipv4, ipv6})
        {
            if (!answer.addresses.isEmpty())
                ttl = Math.min(ttl, answer.ttlSeconds);

            for (byte[] address : answer.addresses)
            {
                // Blocking providers answer 0.0.0.0 or ::, which would make the app connect to the phone itself
                if (!isUnspecified(address))
                    addresses.add(InetAddress.getByAddress(host, address));
            }
        }

        Cached entry = addresses.isEmpty()
                ? new Cached(null, now + TimeUnit.SECONDS.toNanos(NEGATIVE_TTL_SECONDS))
                : new Cached(addresses.toArray(new InetAddress[0]), now + TimeUnit.SECONDS.toNanos(Math.max(ttl, MIN_TTL_SECONDS)));
        synchronized (cache)
        {
            cache.put(key, entry);
        }

        return entry.addresses(host);
    }

    private DnsMessage.Answer exchange(byte[] query, int type) throws IOException
    {
        try
        {
            // Uses the app's TLS settings, including its network security config, like its own connections
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(query.length);
            connection.setRequestProperty("Content-Type", MEDIA_TYPE);
            connection.setRequestProperty("Accept", MEDIA_TYPE);

            try (OutputStream out = connection.getOutputStream())
            {
                out.write(query);
            }

            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK)
            {
                connection.disconnect();
                throw new IOException("DNS provider answered HTTP " + status);
            }

            // Reading to the end and closing, without disconnect(), lets the connection be reused for the next lookup
            try (InputStream in = connection.getInputStream())
            {
                return DnsMessage.parse(readAll(in), type);
            }
        }
        catch (IOException e)
        {
            retryAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(RETRY_AFTER_SECONDS);

            // Rewrapped so that an UnknownHostException for the provider itself is not taken as an answer about the host
            throw new IOException("DNS over HTTPS lookup failed", e);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream(512);
        byte[] buffer = new byte[4096];

        for (int read; (read = in.read(buffer)) != -1; )
        {
            out.write(buffer, 0, read);
            if (out.size() > MAX_MESSAGE_SIZE)
                throw new IOException("DNS answer too large");
        }

        return out.toByteArray();
    }

    private static boolean isUnspecified(byte[] address)
    {
        for (byte b : address)
        {
            if (b != 0)
                return false;
        }

        return true;
    }

    private static final class Cached
    {
        /** Null when the host has no address. */
        private final InetAddress[] addresses;
        private final long expiresAt;

        Cached(InetAddress[] addresses, long expiresAt)
        {
            this.addresses = addresses;
            this.expiresAt = expiresAt;
        }

        InetAddress[] addresses(String host) throws UnknownHostException
        {
            if (addresses == null)
                throw new UnknownHostException("Unable to resolve host \"" + host + "\": No address associated with hostname");

            return addresses;
        }
    }
}
