package com.eriksonjthomas.interfaceposition;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.input.MouseManager;
import org.junit.Test;
import org.mockito.Answers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Exercises the native resize listener as well as the plugin's final widget positions. */
public class InterfacePositionNativeLayoutTest
{
    @Test
    public void nativeHeightDoesNotFeedBackIntoSuccessiveFramesInLandscapeOrPortrait() throws Exception
    {
        int[][] layouts = {{1280, 600, 334}, {1280, 800, 603}, {765, 1000, 803}};
        for (int group : new int[]{161, 164})
        {
            for (int[] layout : layouts)
            {
                NativeFixture f = new NativeFixture(layout[0], layout[1], layout[2], group);
                int nativeHeight = f.bank.height;
                List<int[]> nativeState = f.nativeState();
                f.plugin.startUp();
                for (int frame = 0; frame < 20; frame++)
                {
                    f.frame();
                    assertEquals("Plugin positioning must not change the input to native bank sizing (frame "
                        + frame + ", canvas " + layout[0] + "x" + layout[1] + ")", nativeHeight, f.bank.height);
                    assertEquals(488, f.bank.width);
                    f.assertNativeState(nativeState);
                }
                assertCenteredAndClickable(f);
            }
        }
    }

    @Test
    public void centeringUsesTheFullLogicalCanvasWhenInventoryReservesParentWidth() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            NativeFixture f = new NativeFixture(765, 1000, 334, group);
            assertEquals("The native parent reserves space for side panels", group == 161 ? 515 : 550, f.area.width);
            assertTrue("The native bank fits before the plugin moves it", f.area.bounds().contains(f.bank.bounds()));
            f.plugin.startUp();
            f.frame();
            assertCenteredAndClickable(f);
            assertEquals(new Rectangle(138, 334, 488, 331), f.bank.bounds());
            assertEquals(new Rectangle(178, 404, 32, 32), f.item.widget.getBounds());
        }
    }

    @Test
    public void resizingBetweenLandscapeAndPortraitPreservesNativeBankSize() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            NativeFixture f = new NativeFixture(1280, 800, 603, group);
            f.plugin.startUp();
            int[][] canvases = {{1280, 800}, {780, 1100}, {1600, 800}, {1280, 800}};
            for (int[] canvas : canvases)
            {
                f.resize(canvas[0], canvas[1]);
                for (int frame = 0; frame < 8; frame++)
                {
                    f.frame();
                    assertEquals("A viewport resize must not shrink the native bank", 600, f.bank.height);
                    assertEquals(488, f.bank.width);
                }
                assertCenteredAndClickable(f);
            }
        }
    }

    @Test
    public void forcedPositionSentinelNeverDisablesOneAxisOfAManualPosition() throws Exception
    {
        NativeFixture f = new NativeFixture(1280, 800, 334, 161);
        Rectangle nativeBank = f.bank.bounds();
        f.mode = InterfacePositionMode.ALT_DRAG;
        f.saved = (nativeBank.x - 1) + "," + (nativeBank.y - 1);
        f.plugin.startUp();
        f.frame();
        assertTrue("An intentional translation must not use the native -1 reset sentinel", f.area.forcedX != -1);
        assertTrue(f.area.forcedY != -1);
        Rectangle placed = f.bank.bounds();
        assertTrue(Math.abs(placed.x - (nativeBank.x - 1)) <= 1);
        assertTrue(Math.abs(placed.y - (nativeBank.y - 1)) <= 1);
        for (int frame = 0; frame < 8; frame++)
        {
            f.frame();
            assertEquals("Sentinel avoidance must not accumulate movement across frames", placed, f.bank.bounds());
        }
        f.plugin.shutDown();
        assertEquals(-1, f.area.forcedX);
        assertEquals(-1, f.area.forcedY);
        assertEquals(nativeBank, f.bank.bounds());
    }

    @Test
    public void occupiedSiblingPanelsYieldToNativeLayoutAndEmptyContainersRemainCompatible() throws Exception
    {
        for (int group : new int[]{161, 164})
        {
            for (int component : new int[]{17, 18})
            {
                NativeFixture f = new NativeFixture(1280, 800, 334, group);
                Rectangle nativeBank = f.bank.bounds();
                Node sibling = f.node((group << 16) | component, f.area, 0, 0, 100, 100, 0, 0, 0, 0);
                f.root.revalidate();
                f.plugin.startUp();
                f.frame();
                assertCenteredAndClickable(f);

                Node content = f.node(9_000_004, sibling, 0, 0, 100, 100, 0, 0, 0, 0);
                content.type = 4;
                content.text = "Another active interface";
                f.root.revalidate();
                f.frame();
                assertEquals("Do not move a shared wrapper containing another active panel", nativeBank, f.bank.bounds());
                assertEquals(-1, f.area.forcedX);
                assertEquals(-1, f.area.forcedY);

                content.hidden = true;
                f.frame();
                assertCenteredAndClickable(f);
            }
        }
    }

    @Test
    public void anAlreadyClippedNativeBankKeepsItsNativeLayoutAndDimensions() throws Exception
    {
        NativeFixture f = new NativeFixture(600, 1000, 334, 161);
        Rectangle nativeBank = f.bank.bounds();
        List<int[]> nativeState = f.nativeState();
        assertFalse(f.area.bounds().contains(nativeBank));
        f.plugin.startUp();
        f.frame();
        assertEquals(nativeBank, f.bank.bounds());
        f.assertNativeState(nativeState);
        assertEquals(-1, f.area.forcedX);
        assertEquals(-1, f.area.forcedY);
    }

    @Test
    public void shutdownDoesNotClearAnotherOwnersNewForcedPosition() throws Exception
    {
        NativeFixture f = new NativeFixture(1280, 800, 334, 161);
        f.plugin.startUp();
        f.frame();
        f.area.widget.setForcedPosition(9, 10);
        f.area.widget.revalidate();
        Rectangle replacement = f.bank.bounds();
        for (int frame = 0; frame < 4; frame++)
        {
            f.frame();
            assertEquals("Do not reclaim a wrapper that another owner has moved", replacement, f.bank.bounds());
        }
        f.plugin.shutDown();
        assertEquals(9, f.area.forcedX);
        assertEquals(10, f.area.forcedY);
        assertEquals(replacement, f.bank.bounds());
    }

    private static void assertCenteredAndClickable(NativeFixture f)
    {
        Rectangle expected = new Rectangle((f.canvasWidth - 488) / 2,
            (f.canvasHeight - f.bank.height) / 2, 488, f.bank.height);
        assertEquals("Center against the logical canvas, including its reserved side-panel region", expected, f.bank.bounds());
        assertTrue("The complete bank must remain within the logical canvas",
            new Rectangle(0, 0, f.canvasWidth, f.canvasHeight).contains(f.bank.bounds()));
        assertTrue("Native clipping must contain the moved bank", f.infinite.bounds().contains(f.bank.bounds()));
        assertTrue("The translated foreground wrapper must also retain the complete bank", f.area.bounds().contains(f.bank.bounds()));
        assertTrue("The modal must retain clickable native bank contents", f.modal.bounds().contains(f.item.widget.getBounds()));
        assertEquals(new Rectangle(expected.x + 40, expected.y + 70, 32, 32), f.item.widget.getBounds());
    }

    /**
     * Cached native hierarchy: full-canvas 161:34 -> 161:94 -> reserved area 161:15
     * -> centered modal 161:16 -> fill-parent BANKMAIN:INFINITE -> BANKMAIN:UNIVERSE.
     * Native script 840 uses INFINITE.height, not the viewport: bank height is
     * min(800, parentHeight - 3). A resize listener runs before the next render.
     */
    private static final class NativeFixture
    {
        final Client client = mock(Client.class);
        final InterfacePositionPlugin plugin = new InterfacePositionPlugin();
        final Map<Integer, Widget> widgets = new HashMap<>();
        final List<Node> nodes = new ArrayList<>();
        final Node root;
        final Node area;
        final Node modal;
        final Node infinite;
        final Node bank;
        final Node item;
        int canvasWidth;
        int canvasHeight;
        boolean nativeResizeQueued;
        InterfacePositionMode mode = InterfacePositionMode.ALWAYS_CENTERED;
        String saved = "";

        NativeFixture(int width, int height, int modalHeight, int group)
        {
            canvasWidth = width;
            canvasHeight = height;
            when(client.getWidget(anyInt())).thenAnswer(i -> widgets.get(i.<Integer>getArgument(0)));
            when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
            when(client.isResized()).thenReturn(true);
            when(client.getCanvasWidth()).thenAnswer(i -> canvasWidth);
            when(client.getCanvasHeight()).thenAnswer(i -> canvasHeight);
            InterfacePositionConfig config = mock(InterfacePositionConfig.class);
            when(config.bankEnabled()).thenReturn(true);
            when(config.mode()).thenAnswer(i -> mode);
            when(config.savedPosition()).thenAnswer(i -> saved);
            plugin.client = client;
            plugin.clientThread = mock(ClientThread.class);
            doAnswer(i -> { i.<Runnable>getArgument(0).run(); return null; }).when(plugin.clientThread)
                .invokeLater(any(Runnable.class));
            plugin.configManager = mock(ConfigManager.class);
            plugin.mouseManager = mock(MouseManager.class);
            plugin.config = config;
            root = node((group << 16) | (group == 164 ? 66 : 34), null, 0, 0, width, height, 0, 0, 0, 0);
            Node layer = node((group << 16) | (group == 164 ? 91 : 94), root, 0, 0, 0, 0, 1, 1, 1, 1);
            area = node((group << 16) | 15, layer, 0, 0, group == 164 ? 215 : 250, 165, 0, 0, 1, 1);
            modal = node((group << 16) | 16, area, 0, 0, 512, modalHeight, 1, 1, 0, 0);
            infinite = node(InterfaceID.Bankmain.INFINITE, modal, 0, 0, 0, 0, 0, 0, 1, 1);
            bank = node(InterfaceID.Bankmain.UNIVERSE, infinite, 0, 0, 488, 330, 1, 1, 0, 0);
            node(InterfaceID.Bankmain.TITLE, bank, 30, 4, 400, 24, 0, 0, 0, 0);
            item = node(9_000_003, bank, 40, 70, 32, 32, 0, 0, 0, 0);
            root.revalidate();
            nativeResizeQueued = true;
            runNativeResize();
        }

        Node node(int id, Node parent, int x, int y, int width, int height,
            int xMode, int yMode, int widthMode, int heightMode)
        {
            Node node = new Node(this, id, parent, x, y, width, height, xMode, yMode, widthMode, heightMode);
            widgets.put(id, node.widget);
            nodes.add(node);
            return node;
        }

        List<int[]> nativeState()
        {
            List<int[]> state = new ArrayList<>();
            for (Node node : nodes)
            {
                state.add(new int[]{node.originalX, node.originalY, node.originalWidth, node.originalHeight,
                    node.xMode, node.yMode, node.widthMode, node.heightMode, node.width, node.height,
                    node == area ? 0 : node.x, node == area ? 0 : node.y});
            }
            return state;
        }

        void assertNativeState(List<int[]> expected)
        {
            List<int[]> actual = nativeState();
            assertEquals(expected.size(), actual.size());
            for (int i = 0; i < expected.size(); i++)
            {
                assertArrayEquals("All native sizes and inner positions are preserved for node " + i,
                    expected.get(i), actual.get(i));
            }
        }

        void resize(int width, int height)
        {
            canvasWidth = width;
            canvasHeight = height;
            root.originalWidth = width;
            root.originalHeight = height;
            root.revalidate();
        }

        void frame()
        {
            runNativeResize();
            plugin.onBeforeRender(new BeforeRender());
        }

        void runNativeResize()
        {
            if (nativeResizeQueued)
            {
                nativeResizeQueued = false;
                bank.originalWidth = 488;
                bank.originalHeight = Math.min(800, infinite.height - 3);
                bank.widthMode = bank.heightMode = 0;
                bank.originalX = 0;
                bank.originalY = (infinite.height - bank.originalHeight) / 2;
                bank.xMode = 1;
                bank.yMode = 2;
                bank.revalidate();
            }
        }
    }

    private static final class Node
    {
        final NativeFixture fixture;
        final Widget widget;
        final Node parent;
        final List<Node> children = new ArrayList<>();
        int originalX, originalY, originalWidth, originalHeight;
        int xMode, yMode, widthMode, heightMode;
        int x, y, width, height;
        int forcedX = -1, forcedY = -1;
        int type;
        String text = "";
        boolean hidden;

        Node(NativeFixture fixture, int id, Node parent, int x, int y, int width, int height,
            int xMode, int yMode, int widthMode, int heightMode)
        {
            this.fixture = fixture;
            this.parent = parent;
            this.originalX = x;
            this.originalY = y;
            this.originalWidth = width;
            this.originalHeight = height;
            this.xMode = xMode;
            this.yMode = yMode;
            this.widthMode = widthMode;
            this.heightMode = heightMode;
            if (parent != null) parent.children.add(this);
            widget = mock(Widget.class, invocation ->
            {
                switch (invocation.getMethod().getName())
                {
                    case "getId": return id;
                    case "getParent": return parent == null ? null : parent.widget;
                    case "getRelativeX": return this.x;
                    case "getRelativeY": return this.y;
                    case "getWidth": return this.width;
                    case "getHeight": return this.height;
                    case "getOriginalX": return originalX;
                    case "getOriginalY": return originalY;
                    case "getOriginalWidth": return originalWidth;
                    case "getOriginalHeight": return originalHeight;
                    case "getXPositionMode": return this.xMode;
                    case "getYPositionMode": return this.yMode;
                    case "getWidthMode": return this.widthMode;
                    case "getHeightMode": return this.heightMode;
                    case "getType": return type;
                    case "getText": return text;
                    case "isHidden": return hidden;
                    case "getBounds": return bounds();
                    case "getStaticChildren": return children.stream().map(child -> child.widget).toArray(Widget[]::new);
                    case "setForcedPosition":
                        forcedX = invocation.getArgument(0);
                        forcedY = invocation.getArgument(1);
                        if (forcedX != -1) this.x = forcedX;
                        if (forcedY != -1) this.y = forcedY;
                        return null;
                    case "setPos":
                        originalX = invocation.getArgument(0);
                        originalY = invocation.getArgument(1);
                        if (invocation.getArguments().length == 4)
                        {
                            this.xMode = invocation.getArgument(2);
                            this.yMode = invocation.getArgument(3);
                        }
                        return invocation.getMock();
                    case "setSize":
                        originalWidth = invocation.getArgument(0);
                        originalHeight = invocation.getArgument(1);
                        if (invocation.getArguments().length == 4)
                        {
                            this.widthMode = invocation.getArgument(2);
                            this.heightMode = invocation.getArgument(3);
                        }
                        return invocation.getMock();
                    case "revalidate":
                    case "revalidateScroll": revalidate(); return null;
                    default: return Answers.RETURNS_DEFAULTS.answer(invocation);
                }
            });
        }

        void revalidate()
        {
            int oldWidth = width;
            int oldHeight = height;
            width = widthMode == 1 ? parent.width - originalWidth : originalWidth;
            height = heightMode == 1 ? parent.height - originalHeight : originalHeight;
            x = forcedX == -1 ? coordinate(originalX, xMode, width, parent == null ? fixture.canvasWidth : parent.width) : forcedX;
            y = forcedY == -1 ? coordinate(originalY, yMode, height, parent == null ? fixture.canvasHeight : parent.height) : forcedY;
            if (this == fixture.infinite && (oldWidth != width || oldHeight != height))
            {
                fixture.nativeResizeQueued = true;
            }
            children.forEach(Node::revalidate);
        }

        private static int coordinate(int original, int mode, int size, int parentSize)
        {
            if (mode == 1) return (parentSize - size) / 2 + original;
            if (mode == 2) return parentSize - size - original;
            return original;
        }

        Rectangle bounds()
        {
            Rectangle result = new Rectangle(x, y, width, height);
            if (parent != null)
            {
                Rectangle outer = parent.bounds();
                result.translate(outer.x, outer.y);
            }
            return result;
        }
    }
}
