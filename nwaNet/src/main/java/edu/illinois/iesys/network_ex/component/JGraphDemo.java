package edu.illinois.iesys.network_ex.component;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;
import java.awt.Color;
import java.awt.Dimension;

import javax.swing.JApplet;

import org.jgraph.JGraph;
import org.jgraph.graph.DefaultGraphCell;
import org.jgraph.graph.GraphConstants;

import org.jgrapht.ListenableGraph;
import org.jgrapht.ext.*;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.ListenableDirectedGraph;

/**
 * A demo applet that shows how to use JGraphX to visualize JGraphT graphs. Applet based on
 * JGraphAdapterDemo.
 *
 */
public class JGraphDemo
        extends
        JApplet
{
    private static final long serialVersionUID = 2202072534703043194L;
    private static final Color     DEFAULT_BG_COLOR = Color.decode( "#FAFBFF" );
    private static final Dimension DEFAULT_SIZE = new Dimension( 1530, 320 );

    private JGraphModelAdapter<Vertex, DefaultEdge> jgxAdapter;
    ListenableGraph<Vertex, DefaultEdge> g;

    public JGraphDemo(ListenableGraph<Vertex, DefaultEdge> g) throws HeadlessException {
        this.g = g;
    }

    private void positionVertexAt( Object vertex, int x, int y ) {
        DefaultGraphCell cell = jgxAdapter.getVertexCell( vertex );
        Map attr = cell.getAttributes(  );
        Rectangle2D b    = GraphConstants.getBounds( attr );

        GraphConstants.setBounds( attr, new Rectangle2D.Double( x, y, b.getWidth(), b.getHeight() ) );

        Map cellAttr = new HashMap(  );
        cellAttr.put( cell, attr );
        jgxAdapter.edit( cellAttr, null, null, null);
    }

    private void adjustDisplaySettings( JGraph jg ) {
        jg.setPreferredSize( DEFAULT_SIZE );

        Color  c   = DEFAULT_BG_COLOR;
        String colorStr = null;

        try {
            colorStr = getParameter( "bgcolor" );
        }
        catch( Exception e ) {}

        if( colorStr != null ) {
            c = Color.decode( colorStr );
        }

        jg.setBackground( c );
    }


    @Override
    public void init()
    {
        // create a visualization using JGraph, via an adapter
        jgxAdapter = new JGraphModelAdapter<>(g);

        JGraph jgraph = new JGraph( jgxAdapter );

        adjustDisplaySettings( jgraph );
        getContentPane(  ).add( jgraph );
        resize( DEFAULT_SIZE );

        // position vertices nicely within JGraph component

        for (Vertex v: g.vertexSet()) {
            positionVertexAt(v, (v.time/80)%1530, (10*v.location.charAt(1) + v.location.charAt(0))%320);
        }
    }
}
