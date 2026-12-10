package it.unimi.dsi.fastutil.ints;
/** Test-only substitute for the subset used by the actual Chunky BVH. Never package. */
public final class IntArrayList implements IntStack {
    private final java.util.ArrayList<Integer> values;
    public IntArrayList(int capacity){values=new java.util.ArrayList<>(capacity);}
    public boolean add(int value){return values.add(value);}
    public int size(){return values.size();}
    public int set(int index,int value){return values.set(index,value);}
    public int[] toIntArray(){return values.stream().mapToInt(Integer::intValue).toArray();}
    public boolean isEmpty(){return values.isEmpty();}
    public int popInt(){return values.remove(values.size()-1);}
    public void push(int value){values.add(value);}
}
