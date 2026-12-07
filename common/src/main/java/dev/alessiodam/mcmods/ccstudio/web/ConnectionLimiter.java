package dev.alessiodam.mcmods.ccstudio.web;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import org.jspecify.annotations.Nullable;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

final class ConnectionLimiter extends ChannelInboundHandlerAdapter {
    private final AtomicInteger active;
    private final Map<InetAddress, AtomicInteger> perAddress;
    private final int max;
    private final int maxPerAddress;
    private boolean counted;
    private @Nullable InetAddress address;

    ConnectionLimiter(AtomicInteger active, Map<InetAddress, AtomicInteger> perAddress, int max, int maxPerAddress) {
        this.active = active;
        this.perAddress = perAddress;
        this.max = max;
        this.maxPerAddress = maxPerAddress;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        if (active.incrementAndGet() > max) {
            active.decrementAndGet();
            ctx.close();
            return;
        }
        if (ctx.channel().remoteAddress() instanceof InetSocketAddress socket && socket.getAddress() != null && !socket.getAddress().isLoopbackAddress()) {
            var remote = socket.getAddress();
            if (perAddress.computeIfAbsent(remote, key -> new AtomicInteger()).incrementAndGet() > maxPerAddress) {
                release(remote);
                active.decrementAndGet();
                ctx.close();
                return;
            }
            address = remote;
        }
        counted = true;
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        if (counted) {
            counted = false;
            active.decrementAndGet();
            if (address != null) release(address);
        }
        super.channelInactive(ctx);
    }

    private void release(InetAddress remote) {
        perAddress.computeIfPresent(remote, (key, count) -> count.decrementAndGet() <= 0 ? null : count);
    }
}
