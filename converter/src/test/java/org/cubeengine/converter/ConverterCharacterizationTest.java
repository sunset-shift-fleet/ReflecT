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
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.HashSet;
import java.util.UUID;
import java.util.logging.Level;

import org.cubeengine.converter.converter.BooleanConverter;
import org.cubeengine.converter.converter.ByteConverter;
import org.cubeengine.converter.converter.ClassConverter;
import org.cubeengine.converter.converter.DateConverter;
import org.cubeengine.converter.converter.DoubleConverter;
import org.cubeengine.converter.converter.EnumConverter;
import org.cubeengine.converter.converter.FileConverter;
import org.cubeengine.converter.converter.FloatConverter;
import org.cubeengine.converter.converter.IntegerConverter;
import org.cubeengine.converter.converter.LevelConverter;
import org.cubeengine.converter.converter.LocaleConverter;
import org.cubeengine.converter.converter.LongConverter;
import org.cubeengine.converter.converter.ShortConverter;
import org.cubeengine.converter.converter.StringConverter;
import org.cubeengine.converter.converter.UUIDConverter;
import org.cubeengine.converter.converter.generic.ArrayConverter;
import org.cubeengine.converter.converter.generic.CollectionConverter;
import org.cubeengine.converter.converter.generic.MapConverter;
import org.cubeengine.converter.node.BooleanNode;
import org.cubeengine.converter.node.ByteNode;
import org.cubeengine.converter.node.DoubleNode;
import org.cubeengine.converter.node.FloatNode;
import org.cubeengine.converter.node.IntNode;
import org.cubeengine.converter.node.ListNode;
import org.cubeengine.converter.node.LongNode;
import org.cubeengine.converter.node.MapNode;
import org.cubeengine.converter.node.Node;
import org.cubeengine.converter.node.NullNode;
import org.cubeengine.converter.node.ShortNode;
import org.cubeengine.converter.node.StringNode;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Characterization tests for the individual converters and exceptions.
 */
public class ConverterCharacterizationTest
{
    enum Color { RED, GREEN }

    List<String> stringList;
    Set<Integer> intSet;
    SortedSet<Integer> sortedSet;
    ArrayList<String> arrayList;
    Collection<String> collection;
    Map<String, Integer> stringIntMap;
    Map<Integer, String> intStringMap;
    LinkedHashMap<String, String> linkedMap;

    private static Type type(String field) throws Exception
    {
        return ConverterCharacterizationTest.class.getDeclaredField(field).getGenericType();
    }

    private static ParameterizedType ptype(String field) throws Exception
    {
        return (ParameterizedType)type(field);
    }

    private static void assertConversionFailure(ConversionException e, String message, Class converter)
    {
        assertTrue(e.getMessage(), e.getMessage().startsWith(message + "\nConverter: " + converter.getName()));
    }

    // ---- ConversionException & friends ----

    @Test
    public void conversionExceptionMessages()
    {
        ConversionException e = ConversionException.of(new StringConverter(), "thing", "msg");
        assertEquals("msg\nConverter: org.cubeengine.converter.converter.StringConverter\nConverting: thing", e.getMessage());
        assertNull(e.getCause());

        Throwable cause = new RuntimeException("c");
        e = ConversionException.of(new StringConverter(), null, "msg", cause);
        assertEquals("msg\nConverter: org.cubeengine.converter.converter.StringConverter", e.getMessage());
        assertSame(cause, e.getCause());

        e = ConversionException.of(new IntegerConverter(), 5, "m2", cause);
        assertEquals("m2\nConverter: org.cubeengine.converter.converter.IntegerConverter\nConverting: 5", e.getMessage());
        e = ConversionException.of(new IntegerConverter(), null, "m3");
        assertEquals("m3\nConverter: org.cubeengine.converter.converter.IntegerConverter", e.getMessage());
    }

    @Test
    public void simpleExceptions()
    {
        assertEquals("a", new ConverterNotFoundException("a").getMessage());
        assertEquals("b", new InvalidPathException("b").getMessage());
        assertTrue(new ConverterNotFoundException("a") instanceof RuntimeException);
        assertTrue(new InvalidPathException("a") instanceof RuntimeException);
    }

    // ---- primitive-like converters ----

    @Test
    public void integerConverter() throws Exception
    {
        IntegerConverter c = new IntegerConverter();
        assertEquals(5, ((IntNode)c.toNode(5)).getValue().intValue());
        assertEquals(Integer.valueOf(5), c.fromNode(new IntNode(5)));
        assertEquals(Integer.valueOf(12), c.fromNode(StringNode.of("12")));
        assertEquals(Integer.valueOf(-3), c.fromNode(new LongNode(-3L)));
        try { c.fromNode(StringNode.of("x")); fail(); }
        catch (ConversionException e)
        {
            assertConversionFailure(e, "Node incompatible with Integer!", IntegerConverter.class);
            assertTrue(e.getCause() instanceof NumberFormatException);
        }
        try { c.fromNode(StringNode.of(" 1")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Integer!", IntegerConverter.class); }
        try { c.fromNode(new DoubleNode(1.5)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Integer!", IntegerConverter.class); }
    }

    @Test
    public void longConverter() throws Exception
    {
        LongConverter c = new LongConverter();
        assertEquals(Long.valueOf(7), c.fromNode(new LongNode(7L)));
        assertEquals(Long.valueOf(8), c.fromNode(StringNode.of("8")));
        assertEquals(Long.valueOf(9), c.fromNode(new IntNode(9)));
        assertTrue(c.toNode(7L) instanceof LongNode);
        try { c.fromNode(StringNode.of("x")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Long!", LongConverter.class); }
    }

    @Test
    public void shortConverter() throws Exception
    {
        ShortConverter c = new ShortConverter();
        assertEquals(Short.valueOf((short)7), c.fromNode(new ShortNode((short)7)));
        assertEquals(Short.valueOf((short)8), c.fromNode(StringNode.of("8")));
        assertTrue(c.toNode((short)7) instanceof ShortNode);
        try { c.fromNode(StringNode.of("99999")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Short!", ShortConverter.class); }
    }

    @Test
    public void byteConverter() throws Exception
    {
        ByteConverter c = new ByteConverter();
        assertEquals(Byte.valueOf((byte)7), c.fromNode(new ByteNode((byte)7)));
        assertEquals(Byte.valueOf((byte)8), c.fromNode(StringNode.of("8")));
        assertTrue(c.toNode((byte)7) instanceof ByteNode);
        try { c.fromNode(StringNode.of("200")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Byte!", ByteConverter.class); }
    }

    @Test
    public void doubleConverter() throws Exception
    {
        DoubleConverter c = new DoubleConverter();
        assertEquals(Double.valueOf(1.5), c.fromNode(new DoubleNode(1.5)));
        assertEquals(Double.valueOf(2.5), c.fromNode(StringNode.of("2.5")));
        assertEquals(Double.valueOf(3), c.fromNode(new IntNode(3)));
        assertTrue(c.toNode(1.5) instanceof DoubleNode);
        try { c.fromNode(StringNode.of("x")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Double!", DoubleConverter.class); }
    }

    @Test
    public void floatConverter() throws Exception
    {
        FloatConverter c = new FloatConverter();
        assertEquals(Float.valueOf(1.5f), c.fromNode(new FloatNode(1.5f)));
        assertEquals(Float.valueOf(2.5f), c.fromNode(StringNode.of("2.5")));
        assertTrue(c.toNode(1.5f) instanceof FloatNode);
        try { c.fromNode(StringNode.of("x")); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node Incompatible with Float", FloatConverter.class); }
    }

    @Test
    public void booleanConverter() throws Exception
    {
        BooleanConverter c = new BooleanConverter();
        assertEquals(Boolean.TRUE, ((BooleanNode)c.toNode(true)).getValue());
        assertEquals(Boolean.FALSE, ((BooleanNode)c.toNode(false)).getValue());
        assertEquals(Boolean.TRUE, c.fromNode(BooleanNode.trueNode()));
        assertEquals(Boolean.FALSE, c.fromNode(BooleanNode.falseNode()));
        for (String s : new String[]{"true", "TRUE", "On", "yes", "YES", "1"})
        {
            assertEquals(s, Boolean.TRUE, c.fromNode(StringNode.of(s)));
        }
        for (String s : new String[]{"false", "False", "off", "NO", "0"})
        {
            assertEquals(s, Boolean.FALSE, c.fromNode(StringNode.of(s)));
        }
        assertEquals(Boolean.TRUE, c.fromNode(new IntNode(1)));
        assertEquals(Boolean.FALSE, c.fromNode(new IntNode(0)));
        for (Node n : new Node[]{StringNode.of("maybe"), StringNode.of(" true"), new IntNode(2), NullNode.emptyNode()})
        {
            try { c.fromNode(n); fail(); }
            catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Boolean!", BooleanConverter.class); }
        }
    }

    @Test
    public void stringConverter() throws Exception
    {
        StringConverter c = new StringConverter();
        assertEquals("a", ((StringNode)c.toNode("a")).getValue());
        assertEquals("a b", c.fromNode(StringNode.of("  a b \n")));
        assertEquals("5", c.fromNode(new IntNode(5)));
        assertEquals("", c.fromNode(NullNode.emptyNode()));
        assertEquals("true", c.fromNode(BooleanNode.trueNode()));
    }

    @Test
    public void uuidConverter() throws Exception
    {
        UUIDConverter c = new UUIDConverter();
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        assertEquals("123e4567-e89b-12d3-a456-426614174000", ((StringNode)c.toNode(uuid)).getValue());
        assertEquals(uuid, c.fromNode(StringNode.of("123e4567-e89b-12d3-a456-426614174000")));
        try { c.fromNode(new IntNode(1)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with UUID!", UUIDConverter.class); }
        try { c.fromNode(StringNode.of("nope")); fail(); }
        catch (IllegalArgumentException expected) { /* not wrapped in ConversionException */ }
    }

    @Test
    public void dateConverter() throws Exception
    {
        DateConverter c = new DateConverter();
        assertEquals("2014-12-27", ((StringNode)c.toNode(Date.valueOf("2014-12-27"))).getValue());
        assertEquals(Date.valueOf("2014-12-27"), c.fromNode(StringNode.of("2014-12-27")));
        try { c.fromNode(new IntNode(1)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node incompatible with Date!", DateConverter.class); }
        try { c.fromNode(StringNode.of("garbage")); fail(); }
        catch (IllegalArgumentException expected) { /* not wrapped in ConversionException */ }
    }

    @Test
    public void levelConverter() throws Exception
    {
        LevelConverter c = new LevelConverter();
        assertEquals("WARNING", ((StringNode)c.toNode(Level.WARNING)).getValue());
        assertSame(Level.WARNING, c.fromNode(StringNode.of("WARNING")));
        assertSame(Level.INFO, c.fromNode(StringNode.of("800")));
        assertSame(Level.OFF, c.fromNode(BooleanNode.falseNode()));
        try { c.fromNode(StringNode.of("nonsense")); fail(); }
        catch (ConversionException e)
        {
            assertConversionFailure(e, "Unknown Level: nonsense", LevelConverter.class);
            assertTrue(e.getCause() instanceof IllegalArgumentException);
        }
        // current behaviour: true is rejected although the comment says it maps to ALL
        try { c.fromNode(BooleanNode.trueNode()); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node is not a StringNode OR BooleanNode!", LevelConverter.class); }
        try { c.fromNode(new IntNode(1)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Node is not a StringNode OR BooleanNode!", LevelConverter.class); }
    }

    @Test
    public void localeConverter() throws Exception
    {
        LocaleConverter c = new LocaleConverter();
        assertEquals("de_DE", ((StringNode)c.toNode(Locale.GERMANY)).getValue());
        assertEquals("en_", ((StringNode)c.toNode(Locale.ENGLISH)).getValue());
        assertEquals("fr_CA", ((StringNode)c.toNode(new Locale("FR", "ca"))).getValue());
        assertEquals(new Locale("en", "US"), c.fromNode(StringNode.of("en_US")));
        assertEquals(new Locale("en", "US"), c.fromNode(StringNode.of(" en-US ")));
        assertEquals(new Locale("de", ""), c.fromNode(StringNode.of("de")));
        assertEquals(new Locale("en", "US"), c.fromNode(StringNode.of("english_USA")));
        assertEquals(new Locale("en", "UK"), c.fromNode(StringNode.of("en_UK_extra")));
        assertEquals(new Locale("deu", ""), c.fromNode(StringNode.of("deu")));
        try { c.fromNode(new IntNode(1)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Locales can only be loaded from a string node!", LocaleConverter.class); }
    }

    @Test
    public void classConverter() throws Exception
    {
        ClassConverter c = new ClassConverter();
        assertEquals("java.lang.String", ((StringNode)c.toNode(String.class)).getValue());
        assertEquals(String.class, c.fromNode(StringNode.of("java.lang.String")));
        assertEquals(ConverterCharacterizationTest.class,
                     c.fromNode(StringNode.of(ConverterCharacterizationTest.class.getName())));
        try { c.fromNode(StringNode.of("no.such.Clazz")); fail(); }
        catch (ConversionException e)
        {
            assertConversionFailure(e, "The class wasn't found.", ClassConverter.class);
            assertTrue(e.getCause() instanceof ClassNotFoundException);
        }
        try { c.fromNode(new IntNode(1)); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "The node type isn't supported for a class.", ClassConverter.class); }
    }

    @Test
    public void fileConverter() throws Exception
    {
        FileConverter c = new FileConverter();
        File file = new File("some" + File.separator + "relative.txt");
        assertEquals(file.getAbsolutePath(), ((StringNode)c.toNode(file)).getValue());
        assertEquals(new File("rel.txt"), c.fromNode(StringNode.of("  rel.txt  ")));
        assertEquals(new File("5"), c.fromNode(new IntNode(5)));
    }

    @Test
    public void enumConverter() throws Exception
    {
        EnumConverter c = new EnumConverter();
        ConverterManager manager = ConverterManager.defaultManager();
        assertEquals("RED", ((StringNode)c.toNode(Color.RED, manager)).getValue());
        assertSame(Color.GREEN, c.fromNode(StringNode.of("green"), Color.class, manager));
        assertSame(Color.RED, c.fromNode(StringNode.of("RED"), Color.class, manager));
        try { c.fromNode(StringNode.of("blue"), Color.class, manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Enum value not found!", EnumConverter.class); }
        try { c.fromNode(NullNode.emptyNode(), Color.class, manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Enum value not found!", EnumConverter.class); }
    }

    // ---- generic converters ----

    @Test
    public void collectionFactory() throws Exception
    {
        assertTrue(CollectionConverter.getCollectionFor(ptype("stringList")) instanceof LinkedList);
        assertTrue(CollectionConverter.getCollectionFor(ptype("collection")) instanceof LinkedList);
        assertEquals(HashSet.class, CollectionConverter.getCollectionFor(ptype("intSet")).getClass());
        assertEquals(TreeSet.class, CollectionConverter.getCollectionFor(ptype("sortedSet")).getClass());
        assertEquals(ArrayList.class, CollectionConverter.getCollectionFor(ptype("arrayList")).getClass());
    }

    @Test
    public void collectionConverterToNode() throws Exception
    {
        ConverterManager manager = ConverterManager.defaultManager();
        CollectionConverter c = new CollectionConverter();
        assertTrue(c.toNode(null, manager).getValue().isEmpty());
        assertTrue(c.toNode(new ArrayList<String>(), manager).getValue().isEmpty());
        ListNode node = c.toNode(Arrays.asList("a", 1, null), manager);
        assertEquals(3, node.getValue().size());
        assertEquals("a", ((StringNode)node.getValue().get(0)).getValue());
        assertEquals(Integer.valueOf(1), ((IntNode)node.getValue().get(1)).getValue());
        assertTrue(node.getValue().get(2) instanceof NullNode);
    }

    @Test
    public void collectionConverterFromNode() throws Exception
    {
        ConverterManager manager = ConverterManager.defaultManager();
        CollectionConverter c = new CollectionConverter();
        ListNode node = ListNode.emptyList();
        node.addNode(StringNode.of("b"));
        node.addNode(StringNode.of("a"));
        node.addNode(StringNode.of("b"));
        Collection result = c.fromNode(node, ptype("stringList"), manager);
        assertEquals(LinkedList.class, result.getClass());
        assertEquals(Arrays.asList("b", "a", "b"), result);

        ListNode ints = ListNode.emptyList();
        ints.addNode(new IntNode(3));
        ints.addNode(StringNode.of("1"));
        ints.addNode(new IntNode(3));
        assertEquals(new HashSet<Integer>(Arrays.asList(1, 3)), c.fromNode(ints, ptype("intSet"), manager));
        Collection sorted = c.fromNode(ints, ptype("sortedSet"), manager);
        assertEquals(Arrays.asList(1, 3), new ArrayList<Object>(sorted));
        assertEquals(new ArrayList<String>(Arrays.asList("b", "a", "b")),
                     c.fromNode(node, ptype("arrayList"), manager));

        try { c.fromNode(MapNode.emptyMap(), ptype("stringList"), manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Cannot convert to Collection! Node is not a ListNode!", CollectionConverter.class); }
    }

    @Test
    public void mapFactory() throws Exception
    {
        assertEquals(LinkedHashMap.class, MapConverter.getMapFor(ptype("stringIntMap")).getClass());
        assertEquals(LinkedHashMap.class, MapConverter.getMapFor(ptype("linkedMap")).getClass());
    }

    @Test
    public void mapConverterToNode() throws Exception
    {
        ConverterManager manager = ConverterManager.defaultManager();
        MapConverter c = new MapConverter();
        assertTrue(((MapNode)c.toNode(null, manager)).isEmpty());
        assertTrue(((MapNode)c.toNode(new LinkedHashMap<String, String>(), manager)).isEmpty());
        Map<Object, Object> map = new LinkedHashMap<Object, Object>();
        map.put("Key", 1);
        map.put(5, "five");
        MapNode node = (MapNode)c.toNode(map, manager);
        assertEquals(Integer.valueOf(1), ((IntNode)node.get("key")).getValue());
        assertEquals("Key", node.getMappedNodes().keySet().iterator().next().equals("key") ? "Key" : "?");
        assertEquals("five", ((StringNode)node.get("5")).getValue());
        assertEquals(Arrays.asList("key", "5"), new ArrayList<String>(node.getMappedNodes().keySet()));
    }

    @Test
    public void mapConverterFromNode() throws Exception
    {
        ConverterManager manager = ConverterManager.defaultManager();
        MapConverter c = new MapConverter();
        MapNode node = MapNode.emptyMap();
        node.set("Foo", new IntNode(1));
        node.set("bar", StringNode.of("2"));
        Map result = c.fromNode(node, ptype("stringIntMap"), manager);
        assertEquals(LinkedHashMap.class, result.getClass());
        Map<String, Integer> expected = new LinkedHashMap<String, Integer>();
        expected.put("Foo", 1);
        expected.put("bar", 2);
        assertEquals(expected, result);
        assertEquals(Arrays.asList("Foo", "bar"), new ArrayList<Object>(result.keySet()));

        MapNode intKeys = MapNode.emptyMap();
        intKeys.set("7", StringNode.of("seven"));
        Map byInt = c.fromNode(intKeys, ptype("intStringMap"), manager);
        assertEquals(1, byInt.size());
        assertEquals("seven", byInt.get(7));

        try { c.fromNode(ListNode.emptyList(), ptype("stringIntMap"), manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Cannot convert to Map! Node is not a MapNode!", MapConverter.class); }
    }

    @Test
    public void arrayConverter() throws Exception
    {
        ConverterManager manager = ConverterManager.defaultManager();
        ArrayConverter c = new ArrayConverter();
        ListNode node = (ListNode)c.toNode(new int[]{1, 2}, manager);
        assertEquals(2, node.getValue().size());
        assertTrue(node.getValue().get(0) instanceof IntNode);
        assertTrue(((ListNode)c.toNode(new String[0], manager)).isEmpty());

        int[] ints = (int[])c.fromNode(node, int[].class, manager);
        assertArrayEquals(new int[]{1, 2}, ints);

        ListNode strings = ListNode.emptyList();
        strings.addNode(StringNode.of(" a "));
        strings.addNode(new IntNode(2));
        assertArrayEquals(new String[]{"a", "2"}, (String[])c.fromNode(strings, String[].class, manager));

        try { c.toNode("notAnArray", manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Object to Convert is not an array", ArrayConverter.class); }
        try { c.fromNode(MapNode.emptyMap(), int[].class, manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Cannot convert to Array! Node is not a ListNode!", ArrayConverter.class); }
        try { c.fromNode(strings, String.class, manager); fail(); }
        catch (ConversionException e) { assertConversionFailure(e, "Given type is not an array: java.lang.String", ArrayConverter.class); }
    }
}
