package poderes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** Repete ações a cada tick. A ação devolve false para parar. */
public final class Tarefas {
    private static final class T {
        int t;
        final IntPredicate acao;
        final Runnable fim;
        T(IntPredicate acao, Runnable fim) { this.acao = acao; this.fim = fim; }
    }
    private static final List<T> LISTA = new ArrayList<>();

    public static void repetir(IntPredicate acao) { LISTA.add(new T(acao, null)); }

    public static void depois(int ticks, Runnable fim) {
        LISTA.add(new T(t -> t < ticks, fim));
    }

    static void tick() {
        for (T x : new ArrayList<>(LISTA)) {
            if (!x.acao.test(x.t++)) {
                LISTA.remove(x);
                if (x.fim != null) x.fim.run();
            }
        }
    }

    /** Ao fechar o mundo, desfaz o que ainda está pendente (fogo e magma). */
    static void encerrar() {
        for (T x : new ArrayList<>(LISTA)) if (x.fim != null) x.fim.run();
        LISTA.clear();
    }
}
