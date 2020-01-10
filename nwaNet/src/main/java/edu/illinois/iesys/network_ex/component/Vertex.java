package edu.illinois.iesys.network_ex.component;

public class Vertex {
    final String location;
    final String tail;
    final Integer time;
    final Integer flagSn;

    public Vertex(int time, String location, String tail, Integer flagSn) {
        this.location = location;
        this.time = time;
        this.tail = tail;
        this.flagSn = flagSn;
    }

    public String toString()
    {
        return location + "-" + time +"-" + flagSn + "-" + tail;
    }

    public int hashCode()
    {
        return toString().hashCode();
    }

    public boolean equals(Object o)
    {
        return (o instanceof Vertex) && (toString().equals(o.toString()));
    }
}
