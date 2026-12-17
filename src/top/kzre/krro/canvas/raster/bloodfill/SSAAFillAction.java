package top.kzre.krro.canvas.raster.bloodfill;

import top.kzre.krro.util.pool.*;

import top.kzre.krro.util.tile.Canvas;

final class SSAAFillAction implements FillAction {
    private final FillPredicate predicate;
    private final SSAA antiAlias;
    public SSAAFillAction(FillPredicate predicate, int scale) {
        this.predicate = predicate;
        antiAlias = new SSAA(scale);
    }

    @Override
    public void apply(double x, double y, Canvas canvas, float[] fillColor) {

        int channels = canvas.getChannels();
        FloatsHolder holder = PoolManagers.floats().getHolder();
        FloatsPool pool = holder.getPool(channels);
        float[] tmp = pool.acquire();

        try{

            antiAlias.read(tmp, canvas, x, y, fillColor, predicate);
            canvas.setPixel((int) x, (int) y, tmp);
        }
        finally {
            pool.release(tmp);
        }
    }

    private static final class SSAA {
        private final int scale;

        SSAA(int scale) {
            this.scale = scale;
        }

        public void read(
                float[] dst,
                Canvas canvas,
                double x, double y,
                float[] color,
                FillPredicate predicate) {
            int ix = (int) Math.floor(x);
            int iy = (int) Math.floor(y);
            int channels = canvas.getChannels();
            FloatsHolder holder = PoolManagers.floats().getHolder();
            FloatsPool pool = holder.getPool(channels);
            float[] original = pool.acquire();

            try {
                canvas.getPixel(ix, iy, original);
                float coverage = computeCoverage(x, y, canvas, predicate);
                for (int c = 0; c < channels; c++) {
                    dst[c] = original[c] + (color[c] - original[c]) * coverage;
                }
            } finally {
                pool.release(original);
            }
        }

        private float computeCoverage(double x, double y, Canvas canvas,
                                      FillPredicate predicate) {
            int ix = (int) Math.floor(x);
            int iy = (int) Math.floor(y);
            double step = 1.0 / scale;
            double start = step / 2.0;
            int inside = 0;
            int total = scale * scale;
            for (int sy = 0; sy < scale; sy++) {
                double sampleY = iy + start + sy * step;
                for (int sx = 0; sx < scale; sx++) {
                    double sampleX = ix + start + sx * step;
                    if (predicate.shouldFill((int) sampleX, (int) sampleY, canvas)) {
                        inside++;
                    }
                }
            }
            return (float) inside / total;
        }
    }
}