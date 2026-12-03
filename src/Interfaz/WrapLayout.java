package Interfaz;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/**
 * FlowLayout que baja los componentes a una nueva fila cuando no caben en el ancho disponible.
 * Con FlowLayout normal los botones que no caben quedan cortados y no se ven.
 */
public class WrapLayout extends FlowLayout {

    public WrapLayout(int alineacion, int separacionH, int separacionV) {
        super(alineacion, separacionH, separacionV);
    }

    @Override
    public Dimension preferredLayoutSize(Container padre) {
        return medir(padre, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container padre) {
        Dimension d = medir(padre, false);
        d.width = d.width - (getHgap() + 1);
        return d;
    }

    private Dimension medir(Container padre, boolean preferido) {
        synchronized (padre.getTreeLock()) {
            int anchoPadre = padre.getSize().width;
            if (anchoPadre == 0) {
                anchoPadre = Integer.MAX_VALUE;
            }
            Insets margen = padre.getInsets();
            int anchoMaximo = anchoPadre - (margen.left + margen.right + getHgap() * 2);

            Dimension total = new Dimension(0, 0);
            int anchoFila = 0;
            int altoFila = 0;
            for (int i = 0; i < padre.getComponentCount(); i++) {
                Component c = padre.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d;
                if (preferido) {
                    d = c.getPreferredSize();
                } else {
                    d = c.getMinimumSize();
                }
                if (anchoFila + d.width > anchoMaximo && anchoFila > 0) {
                    agregarFila(total, anchoFila, altoFila);
                    anchoFila = 0;
                    altoFila = 0;
                }
                if (anchoFila != 0) {
                    anchoFila += getHgap();
                }
                anchoFila += d.width;
                altoFila = Math.max(altoFila, d.height);
            }
            agregarFila(total, anchoFila, altoFila);
            total.width += margen.left + margen.right + getHgap() * 2;
            total.height += margen.top + margen.bottom + getVgap() * 2;
            return total;
        }
    }

    private void agregarFila(Dimension total, int anchoFila, int altoFila) {
        total.width = Math.max(total.width, anchoFila);
        if (total.height > 0) {
            total.height += getVgap();
        }
        total.height += altoFila;
    }
}
