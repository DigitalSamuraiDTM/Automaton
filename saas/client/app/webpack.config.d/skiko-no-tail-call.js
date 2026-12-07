// Временный workaround для WebKit 329421 до распространения исправленного Safari.
{
    const skikoLoaderPath = require('path').resolve(
        __dirname,
        '../../../../saas/client/app/webpack/skiko-no-tail-call-loader.cjs',
    );
    const { findTailCallWrappers } = require(skikoLoaderPath);

    config.module = config.module || {};
    config.module.rules = config.module.rules || [];
    config.module.rules.push({ test: /[\\/]skiko\.mjs$/, loader: skikoLoaderPath });

    config.plugins = config.plugins || [];
    config.plugins.push({
        apply(compiler) {
            const { Compilation, WebpackError } = compiler.webpack;
            compiler.hooks.thisCompilation.tap('SkikoNoTailCallCheck', (compilation) => {
                compilation.hooks.processAssets.tap(
                    { name: 'SkikoNoTailCallCheck', stage: Compilation.PROCESS_ASSETS_STAGE_ANALYSE },
                    (assets) => {
                        for (const [name, asset] of Object.entries(assets)) {
                            if (!/\.m?js$/.test(name)) continue;
                            const left = findTailCallWrappers(asset.source().toString());
                            if (left.length > 0) {
                                compilation.errors.push(new WebpackError(
                                    `${name}: ${left.length} Skiko wrapper(s) still tail-call Wasm, e.g. ${left[0]}`,
                                ));
                            }
                        }
                    },
                );
            });
        },
    });
}
