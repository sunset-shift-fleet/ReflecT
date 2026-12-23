/*
 * The MIT License
 * Copyright © 2013 Cube Island
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.cubeengine.converter.node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.cubeengine.converter.InvalidPathException;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Characterization tests: record the current behaviour of the node classes.
 */
public class NodeCharacterizationTest
{
    // Note: new Path("a", "b") binds to the (separator, path) constructor, not the varargs one.
    private static Path p(String... parts)
    {
        return new Path(java.util.Arrays.asList(parts));
    }

    @Test
    public void twoStringConstructorIsSeparatorAndPath()
    {
        assertEquals(java.util.Arrays.asList("b"), new Path("a", "b").getParts());
        assertEquals(java.util.Arrays.asList("x", "y"), new Path("-", "x-y").getParts());
    }

    // ---- Commentable / Node ----

    @Test
    public void commentableCopiesArrays()
    {
        Node node = StringNode.of("x");
        assertNull(node.getComments());
        String[] comments = new String[]{"a", "b"};
        node.setComments(comments);
        comments[0] = "changed";
        assertArrayEquals(new String[]{"a", "b"}, node.getComments());
        node.getComments()[1] = "changed";
        assertArrayEquals(new String[]{"a", "b"}, node.getComments());
        assertNotSame(node.getComments(), node.getComments());
        node.setComments(null);
        assertNull(node.getComments());
    }

    @Test
    public void inheritedFlag()
    {
        Node node = new IntNode(1);
        assertFalse(node.isInherited());
        node.setInherited(true);
        assertTrue(node.isInherited());
    }

    // ---- value nodes ----

    @Test
    public void valueNodes()
    {
        assertEquals("x", StringNode.of("x").getValue());
        assertEquals("StringNode=[x]", StringNode.of("x").asString());
        assertEquals("x", StringNode.of("x").asText());
        assertEquals(Character.valueOf('c'), new CharNode('c').getValue());
        assertEquals("CharNode=[c]", new CharNode('c').asString());
        assertEquals("5", new IntNode(5).asText());
        assertEquals("IntNode=[5]", new IntNode(5).asString());
        assertEquals("1.5", new DoubleNode(1.5).asText());
        assertEquals("7", new ByteNode((byte)7).asText());
        assertEquals("8", new ShortNode((short)8).asText());
        assertEquals("9", new LongNode(9L).asText());
        assertEquals("2.5", new FloatNode(2.5f).asText());
    }

    @Test(expected = NullPointerException.class)
    public void valueNodeAsTextWithNullValueThrows()
    {
        StringNode.of(null).asText();
    }

    @Test
    public void valueNodeAsStringWithNullValue()
    {
        assertEquals("StringNode=[null]", StringNode.of(null).asString());
    }

    @Test
    public void booleanNodes()
    {
        assertEquals(Boolean.TRUE, BooleanNode.trueNode().getValue());
        assertEquals(Boolean.FALSE, BooleanNode.falseNode().getValue());
        assertEquals(Boolean.TRUE, BooleanNode.of(true).getValue());
        assertEquals(Boolean.FALSE, BooleanNode.of(false).getValue());
        assertNotSame(BooleanNode.trueNode(), BooleanNode.trueNode());
        assertEquals("true", BooleanNode.of(true).asText());
        assertEquals("BooleanNode=[false]", BooleanNode.of(false).asString());
    }

    @Test
    public void nullNode()
    {
        NullNode node = NullNode.emptyNode();
        assertNull(node.getValue());
        assertEquals("", node.asText());
        assertEquals("NullNode", node.asString());
        assertNotSame(node, NullNode.emptyNode());
    }

    // ---- Path ----

    @Test
    public void pathFromParts()
    {
        Path path = new Path("a", "b", "c");
        assertEquals(3, path.getSize());
        assertEquals("a", path.getFirst());
        assertEquals("c", path.getLast());
        assertFalse(path.isBasePath());
        assertEquals("a/b/c", path.asString("/"));
        assertEquals("a.b.c", path.asString('.'));
        assertEquals(java.util.Arrays.asList("a", "b", "c"), path.getParts());
    }

    @Test
    public void pathSubPath()
    {
        Path sub = new Path("a", "b", "c").subPath();
        assertEquals("b/c", sub.asString("/"));
        assertEquals("c", sub.subPath().asString("/"));
        assertTrue(sub.subPath().isBasePath());
        assertEquals(0, sub.subPath().subPath().getSize());
    }

    @Test
    public void pathSplitting()
    {
        assertEquals(java.util.Arrays.asList("a", "b", "c"), new Path('/', "a/b/c").getParts());
        assertEquals(java.util.Arrays.asList("a", "b"), new Path(".", "a.b").getParts());
        assertEquals(java.util.Arrays.asList("a", "b"), new Path("::", "a::b").getParts());
        // trailing empty parts are dropped by String.split
        assertEquals(java.util.Arrays.asList("a", "b"), new Path('/', "a/b/").getParts());
        assertEquals(java.util.Arrays.asList(""), new Path('/', "").getParts());
        assertTrue(new Path('/', "a").isBasePath());
    }

    @Test
    public void emptyPath()
    {
        Path path = new Path(Collections.<String>emptyList());
        assertEquals(0, path.getSize());
        assertEquals("", path.asString("/"));
        assertFalse(path.isBasePath());
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void emptyPathGetFirstThrows()
    {
        new Path(Collections.<String>emptyList()).getFirst();
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void emptyPathGetLastThrows()
    {
        // current behaviour: Arrays.asList-backed/empty list access
        new Path(new String[0]).getLast();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void pathPartsAreUnmodifiable()
    {
        new Path("a").getParts().add("b");
    }

    // ---- MapNode ----

    @Test
    public void mapNodeBasics()
    {
        MapNode map = MapNode.emptyMap();
        assertTrue(map.isEmpty());
        assertNull(map.getFirstKey());
        assertEquals("MapNode=[]MapEnd", map.asString());

        StringNode value = StringNode.of("v");
        assertNull(map.set("  Key ", value));
        assertFalse(map.isEmpty());
        assertSame(value, map.get("key"));
        assertSame(value, map.get(" KEY "));
        assertEquals("key", map.getFirstKey());
        assertEquals("  Key ", map.getOriginalKey("key"));
        assertSame(map.getMappedNodes(), map.getValue());
        assertEquals("MapNode=[\nkey: StringNode=[v]]MapEnd", map.asString());

        StringNode replacement = StringNode.of("w");
        assertSame(value, map.set("KEY", replacement));
        assertSame(replacement, map.get("key"));
        assertEquals("KEY", map.getOriginalKey("key"));
    }

    @Test
    public void mapNodeKeepsInsertionOrder()
    {
        MapNode map = MapNode.emptyMap();
        map.set("b", new IntNode(1));
        map.set("a", new IntNode(2));
        map.set("c", new IntNode(3));
        assertEquals(java.util.Arrays.asList("b", "a", "c"), new ArrayList<String>(map.getMappedNodes().keySet()));
        assertEquals("b", map.getFirstKey());
    }

    @Test
    public void mapNodeEmptyKeyThrows()
    {
        try
        {
            MapNode.emptyMap().set("   ", new IntNode(1));
            fail();
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(e.getMessage().startsWith("The key for the following node is empty!"));
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void mapNodeAsTextThrows()
    {
        MapNode.emptyMap().asText();
    }

    @Test
    public void mapNodeNestedPaths()
    {
        MapNode map = MapNode.emptyMap();
        StringNode value = StringNode.of("v");
        assertNull(map.set(new Path("a", "b", "c"), value));
        assertTrue(map.get("a") instanceof MapNode);
        assertSame(value, map.get(new Path("a", "b", "c")));
        assertSame(value, map.get(new Path("A", "B", "C")));
        assertNull(map.get(new Path("a", "x", "c")));
        assertNull(map.get(new Path("x")));
        assertSame(value, ((MapNode)((MapNode)map.get("a")).get("b")).get("c"));
    }

    @Test
    public void mapNodeSetPathThroughValueNodeThrows()
    {
        MapNode map = MapNode.emptyMap();
        map.set("a", StringNode.of("x"));
        try
        {
            map.set(p("a", "b"), StringNode.of("y"));
            fail();
        }
        catch (InvalidPathException e)
        {
            assertEquals("Invalid Path: a/b", e.getMessage());
        }
    }

    @Test
    public void mapNodeGetPathThroughValueNodeThrows()
    {
        MapNode map = MapNode.emptyMap();
        map.set("a", StringNode.of("x"));
        try
        {
            map.get(p("a", "b"));
            fail();
        }
        catch (InvalidPathException e)
        {
            assertEquals("Invalid Path: a/b", e.getMessage());
        }
    }

    @Test
    public void mapNodeRemovePathThroughValueNodeThrows()
    {
        MapNode map = MapNode.emptyMap();
        map.set("a", StringNode.of("x"));
        try
        {
            map.remove(p("a", "b"));
            fail();
        }
        catch (InvalidPathException e)
        {
            assertEquals("Invalid Path: a/b", e.getMessage());
        }
    }

    @Test
    public void mapNodeRemoveDoesNotLowerCaseKey()
    {
        // The javadoc says keys are lowercased, but remove(String) uses the raw key.
        MapNode map = MapNode.emptyMap();
        StringNode value = StringNode.of("v");
        map.set("Key", value);
        assertNull(map.remove(new Path("Key")));
        assertSame(value, map.get("key"));
        assertSame(value, map.remove(new Path("key")));
        assertNull(map.get("key"));
        assertTrue(map.isEmpty());
    }

    @Test
    public void mapNodeRemoveMissingAndNested()
    {
        MapNode map = MapNode.emptyMap();
        assertNull(map.remove(new Path("a")));
        assertNull(map.remove(p("a", "b")));
        StringNode value = StringNode.of("v");
        map.set(p("a", "b"), value);
        assertSame(value, map.remove(p("A", "b")));
        assertNull(map.get(p("a", "b")));
        assertFalse(map.isEmpty());
    }

    @Test
    public void mapNodeRemoveOfNullNodeReturnsNull()
    {
        MapNode map = MapNode.emptyMap();
        map.set("a", NullNode.emptyNode());
        assertNull(map.remove(new Path("a")));
        assertNull(map.get("a"));
    }

    @Test
    public void mapNodeCleanUpEmptyNodes()
    {
        MapNode map = MapNode.emptyMap();
        map.set(p("a", "b"), StringNode.of("v"));
        map.set("empty", MapNode.emptyMap());
        MapNode nested = MapNode.emptyMap();
        nested.set("inner", MapNode.emptyMap());
        map.set("nested", nested);
        map.set("list", ListNode.emptyList());
        map.set("value", new IntNode(1));

        map.cleanUpEmptyNodes();

        assertNotNull(map.get("a"));
        assertNull(map.get("empty"));
        assertNull(map.get("nested"));
        assertNull(map.get("list"));
        assertNotNull(map.get("value"));
        // original key mapping is not cleaned up
        assertEquals("empty", map.getOriginalKey("empty"));
    }

    @Test
    public void mapNodeInheritFrom()
    {
        MapNode parent = MapNode.emptyMap();
        StringNode inheritedValue = StringNode.of("p");
        parent.set("a", inheritedValue);
        parent.set("b", StringNode.of("parentB"));
        parent.set("c", MapNode.emptyMap());
        ((MapNode)parent.get("c")).set("x", StringNode.of("parentX"));

        MapNode child = MapNode.emptyMap();
        StringNode own = StringNode.of("own");
        child.set("b", own);
        child.set("c", MapNode.emptyMap());
        child.set("d", NullNode.emptyNode());
        parent.set("d", StringNode.of("parentD"));

        child.inheritFrom(parent);

        assertSame(inheritedValue, child.get("a"));
        assertTrue(child.get("a").isInherited());
        assertSame(own, child.get("b"));
        assertFalse(own.isInherited());
        assertEquals("parentX", ((StringNode)((MapNode)child.get("c")).get("x")).getValue());
        assertTrue(child.get("c").isInherited() == false);
        assertEquals("parentD", ((StringNode)child.get("d")).getValue());
    }

    @Test
    public void mapNodeInheritFromNonMapDoesNothing()
    {
        MapNode child = MapNode.emptyMap();
        child.inheritFrom(StringNode.of("x"));
        assertTrue(child.isEmpty());
    }

    // ---- ListNode ----

    @Test
    public void listNodeBasics()
    {
        ListNode list = ListNode.emptyList();
        assertTrue(list.isEmpty());
        assertEquals("ListNode=[]ListEnd", list.asString());
        StringNode a = StringNode.of("a");
        StringNode b = StringNode.of("b");
        list.addNode(a);
        list.addNode(b);
        assertFalse(list.isEmpty());
        assertEquals(2, list.getValue().size());
        assertSame(a, list.get("0"));
        assertSame(b, list.get("1"));
        assertEquals("ListNode=[\n- StringNode=[a]\n- StringNode=[b]]ListEnd", list.asString());

        StringNode c = StringNode.of("c");
        assertSame(a, list.set("0", c));
        assertSame(c, list.get("0"));
        assertSame(b, list.get(new Path("1")));
        assertSame(c, list.remove(new Path("0")));
        assertEquals(1, list.getValue().size());
        assertSame(b, list.get("0"));
    }

    @Test
    public void listNodeNestedPath()
    {
        ListNode list = ListNode.emptyList();
        MapNode map = MapNode.emptyMap();
        map.set("k", StringNode.of("v"));
        list.addNode(map);
        assertEquals("v", ((StringNode)list.get(p("0", "k"))).getValue());
        StringNode n = StringNode.of("n");
        assertNull(list.set(p("0", "j"), n));
        assertSame(n, map.get("j"));
        assertSame(n, list.remove(p("0", "j")));
    }

    @Test
    public void listNodeErrors()
    {
        ListNode list = ListNode.emptyList();
        list.addNode(StringNode.of("a"));
        try { list.get("x"); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot get Node! Could not parse ListPath", e.getMessage()); }
        try { list.get("5"); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot get Node! Out of Range!", e.getMessage()); }
        try { list.set("x", StringNode.of("b")); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot set Node! Could not parse ListPath", e.getMessage()); }
        try { list.set("5", StringNode.of("b")); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot set Node! Out of Range!", e.getMessage()); }
        try { list.remove(new Path("x")); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot remove Node! Could not parse ListPath!", e.getMessage()); }
        try { list.remove(new Path("5")); fail(); }
        catch (IllegalArgumentException e) { assertEquals("Cannot remove Node! Out of Range!", e.getMessage()); }
    }

    @Test
    public void listNodeCleanUpEmptyNodes()
    {
        ListNode list = ListNode.emptyList();
        StringNode value = StringNode.of("v");
        list.addNode(value);
        list.addNode(MapNode.emptyMap());
        list.addNode(ListNode.emptyList());
        MapNode nonEmpty = MapNode.emptyMap();
        nonEmpty.set("k", new IntNode(1));
        list.addNode(nonEmpty);
        list.cleanUpEmptyNodes();
        List<Node> remaining = list.getValue();
        assertEquals(2, remaining.size());
        assertSame(value, remaining.get(0));
        assertSame(nonEmpty, remaining.get(1));
    }
}
