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
package org.cubeengine.converter;

import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.logging.Level;

import org.cubeengine.converter.converter.Converter;
import org.cubeengine.converter.converter.IntegerConverter;
import org.cubeengine.converter.converter.SimpleConverter;
import org.cubeengine.converter.converter.StringConverter;
import org.cubeengine.converter.converter.generic.ArrayConverter;
import org.cubeengine.converter.node.IntNode;
import org.cubeengine.converter.node.ListNode;
import org.cubeengine.converter.node.MapNode;
import org.cubeengine.converter.node.Node;
import org.cubeengine.converter.node.NullNode;
import org.cubeengine.converter.node.StringNode;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Characterization tests for {@link ConverterManager}.
 */
public class ConverterManagerCharacterizationTest
{
    enum Color { RED, GREEN }

    List<String> stringList;
    Set<String> stringSet;
    Map<String, List<Integer>> nested;

    private ConverterManager manager;

    @Before
    public void setUp()
    {
        manager = ConverterManager.defaultManager();
    }

    static class Custom
    {
        final String value;
        Custom(String value) { this.value = value; }
    }

    static class SubCustom extends Custom
    {
        SubCustom(String value) { super(value); }
    }

    static class CustomConverter extends SimpleConverter<Custom>
    {
        @Override
        public Node toNode(Custom object) { return StringNode.of("custom:" + object.value); }

        @Override
        public Custom fromNode(Node node) { return new Custom(node.asText()); }
    }

    @Test
    public void defaultConvertersAreRegistered() throws Exception
    {
        assertTrue(manager.matchConverter(int.class) instanceof IntegerConverter);
        assertTrue(manager.matchConverter(Integer.class) instanceof IntegerConverter);
        assertTrue(manager.matchConverter(String.class) instanceof StringConverter);
        assertNotNull(manager.matchConverter(File.class));
        assertNotNull(manager.matchConverter(Locale.class));
        assertNotNull(manager.matchConverter(Level.class));
        assertNotNull(manager.matchConverter(Color.class));
        assertNotNull(manager.matchConverter(ArrayList.class));
        assertNotNull(manager.matchConverter(LinkedHashMap.class));
        assertNotNull(manager.getConverterByClass(ArrayConverter.class));
        assertNull(manager.getConverterByClass(CustomConverter.class));
    }

    @Test
    public void matchConverterNullAndUnknown()
    {
        assertNull(manager.matchConverter(null));
        try
        {
            manager.matchConverter(Object.class);
            fail();
        }
        catch (ConverterNotFoundException e)
        {
            assertEquals("Converter not found for: java.lang.Object", e.getMessage());
        }
        try
        {
            manager.matchConverter(int[].class);
            fail();
        }
        catch (ConverterNotFoundException e)
        {
            assertEquals("Converter not found for: [I", e.getMessage());
        }
    }

    @Test
    public void registerConverter() throws Exception
    {
        CustomConverter converter = new CustomConverter();
        assertSame(manager, manager.registerConverter(converter, Custom.class));
        assertSame(converter, manager.matchConverter(Custom.class));
        assertSame(converter, manager.getConverterByClass(CustomConverter.class));
        // subclasses are matched and cached
        assertSame(converter, manager.matchConverter(SubCustom.class));
        assertEquals("custom:x", manager.convertToNode(new SubCustom("x")).asText());
        Custom back = manager.convertFromNode(StringNode.of("y"), Custom.class);
        assertEquals("y", back.value);
    }

    @Test
    public void registerConverterIgnoresNulls()
    {
        assertSame(manager, manager.registerConverter(null, Custom.class));
        assertSame(manager, manager.registerConverter(new CustomConverter(), (Class[])null));
        assertNull(manager.getConverterByClass(CustomConverter.class));
        try
        {
            manager.matchConverter(Custom.class);
            fail();
        }
        catch (ConverterNotFoundException expected)
        {
        }
    }

    @Test
    public void removeConverterByKeyClassAndConverterClass() throws Exception
    {
        manager.removeConverter(Integer.class);
        // int.class still maps to the same converter
        assertTrue(manager.matchConverter(int.class) instanceof IntegerConverter);
        // removing by converter class removes all keys using it
        assertSame(manager, manager.removeConverter(IntegerConverter.class));
        try
        {
            manager.matchConverter(int.class);
            fail();
        }
        catch (ConverterNotFoundException expected)
        {
        }
        assertNull(manager.getConverterByClass(IntegerConverter.class));
        assertNotNull(manager.matchConverter(String.class));
    }

    @Test
    public void removeConvertersClearsEverything() throws Exception
    {
        assertSame(manager, manager.removeConverters());
        try
        {
            manager.matchConverter(String.class);
            fail();
        }
        catch (ConverterNotFoundException expected)
        {
        }
        assertNull(manager.getConverterByClass(ArrayConverter.class));
        try
        {
            // array fallback needs the ArrayConverter registered by class
            manager.convertToNode(new int[0]);
            fail();
        }
        catch (NullPointerException expected)
        {
        }
    }

    @Test
    public void subManagerFallsBackToParent() throws Exception
    {
        ConverterManager sub = manager.subManager();
        assertNotSame(manager, sub);
        assertTrue(sub.matchConverter(Integer.class) instanceof IntegerConverter);
        assertNotNull(sub.getConverterByClass(ArrayConverter.class));
        assertEquals("5", sub.convertToNode(5).asText());

        CustomConverter converter = new CustomConverter();
        sub.registerConverter(converter, Custom.class);
        assertSame(converter, sub.matchConverter(Custom.class));
        try
        {
            manager.matchConverter(Custom.class);
            fail();
        }
        catch (ConverterNotFoundException expected)
        {
        }
        // sub manager's own converter wins over parent
        Converter own = new IntegerConverter()
        {
            @Override
            public Node toNode(Integer object) { return StringNode.of("own"); }
        };
        sub.registerConverter(own, Integer.class);
        assertEquals("own", sub.convertToNode(1).asText());
        assertEquals("1", manager.convertToNode(1).asText());
    }

    @Test
    public void withFallback() throws Exception
    {
        ConverterManager other = ConverterManager.defaultManager().removeConverters();
        ConverterManager sub = other.subManager();
        try
        {
            sub.matchConverter(String.class);
            fail();
        }
        catch (ConverterNotFoundException expected)
        {
        }
        assertSame(sub, sub.withFallback(manager));
        assertTrue(sub.matchConverter(String.class) instanceof StringConverter);
    }

    @Test
    public void convertToNode() throws Exception
    {
        assertTrue(manager.convertToNode(null) instanceof NullNode);
        assertEquals("5", manager.convertToNode(5).asText());
        assertTrue(manager.convertToNode(5) instanceof IntNode);
        assertEquals("RED", manager.convertToNode(Color.RED).asText());
        assertEquals("java.lang.String", manager.convertToNode(String.class).asText());
        try
        {
            manager.convertToNode(new Object());
            fail();
        }
        catch (ConverterNotFoundException e)
        {
            assertEquals("Converter not found for: java.lang.Object", e.getMessage());
        }
    }

    @Test
    public void convertToNodeCollectionsAndArrays() throws Exception
    {
        ListNode list = (ListNode)manager.convertToNode(Arrays.asList("a", "b"));
        assertEquals(2, list.getValue().size());
        Node array = manager.convertToNode(new String[]{"a"});
        assertTrue(array instanceof ListNode);
        assertEquals(1, ((ListNode)array).getValue().size());
        Map<String, Integer> map = new LinkedHashMap<String, Integer>();
        map.put("K", 1);
        MapNode mapNode = (MapNode)manager.convertToNode(map);
        assertEquals("1", mapNode.get("k").asText());
        // nested array in array
        ListNode nestedArrays = (ListNode)manager.convertToNode(new int[][]{{1}, {2, 3}});
        assertEquals(2, nestedArrays.getValue().size());
        assertEquals(2, ((ListNode)nestedArrays.getValue().get(1)).getValue().size());
    }

    @Test
    public void convertFromNode() throws Exception
    {
        assertNull(manager.convertFromNode(null, String.class));
        assertNull(manager.convertFromNode(NullNode.emptyNode(), String.class));
        assertNull(manager.convertFromNode(StringNode.of("x"), null));
        assertEquals("x", manager.<String>convertFromNode(StringNode.of(" x "), String.class));
        assertEquals(Integer.valueOf(4), manager.<Integer>convertFromNode(StringNode.of("4"), int.class));
        assertEquals(Integer.valueOf(4), manager.<Integer>convertFromNode(new IntNode(4), Integer.class));
        assertSame(Color.GREEN, manager.<Color>convertFromNode(StringNode.of("green"), Color.class));
        // no converter and not an array: silently null
        assertNull(manager.convertFromNode(StringNode.of("x"), Object.class));
    }

    @Test
    public void convertFromNodeWrapsFailures()
    {
        try
        {
            manager.convertFromNode(StringNode.of("x"), Integer.class);
            fail();
        }
        catch (ConversionException e)
        {
            assertTrue(e.getMessage().startsWith("Node incompatible with Integer!"));
        }
    }

    @Test
    public void convertFromNodeGenerics() throws Exception
    {
        Type listType = getClass().getDeclaredField("stringList").getGenericType();
        ListNode node = ListNode.emptyList();
        node.addNode(StringNode.of("a"));
        node.addNode(new IntNode(2));
        List<String> list = manager.convertFromNode(node, listType);
        assertEquals(LinkedList.class, list.getClass());
        assertEquals(Arrays.asList("a", "2"), list);

        Type setType = getClass().getDeclaredField("stringSet").getGenericType();
        Set<String> set = manager.convertFromNode(node, setType);
        assertEquals(new HashSet<String>(Arrays.asList("a", "2")), set);

        Type nestedType = getClass().getDeclaredField("nested").getGenericType();
        MapNode map = MapNode.emptyMap();
        ListNode inner = ListNode.emptyList();
        inner.addNode(new IntNode(1));
        inner.addNode(StringNode.of("2"));
        map.set("Key", inner);
        Map<String, List<Integer>> result = manager.convertFromNode(map, nestedType);
        assertEquals(1, result.size());
        assertEquals(Arrays.asList(1, 2), result.get("Key"));
    }

    @Test
    public void convertFromNodeArrays() throws Exception
    {
        ListNode node = ListNode.emptyList();
        node.addNode(new IntNode(1));
        node.addNode(StringNode.of("2"));
        int[] ints = manager.convertFromNode(node, int[].class);
        assertArrayEquals(new int[]{1, 2}, ints);
        Integer[] boxed = manager.convertFromNode(node, Integer[].class);
        assertArrayEquals(new Integer[]{1, 2}, boxed);
        String[] strings = manager.convertFromNode(node, String[].class);
        assertArrayEquals(new String[]{"1", "2"}, strings);

        try
        {
            manager.convertFromNode(StringNode.of("x"), int[].class);
            fail();
        }
        catch (ConversionException e)
        {
            assertTrue(e.getMessage().startsWith("Cannot convert to Array! Node is not a ListNode!"));
        }
    }

    @Test
    public void roundTrips() throws Exception
    {
        Type listType = getClass().getDeclaredField("stringList").getGenericType();
        List<String> source = Arrays.asList("x", "y");
        List<String> back = manager.convertFromNode(manager.convertToNode(source), listType);
        assertEquals(source, back);
        int[][] matrix = new int[][]{{1, 2}, {3}};
        int[][] matrixBack = manager.convertFromNode(manager.convertToNode(matrix), int[][].class);
        assertEquals(2, matrixBack.length);
        assertArrayEquals(new int[]{1, 2}, matrixBack[0]);
        assertArrayEquals(new int[]{3}, matrixBack[1]);
    }
}
