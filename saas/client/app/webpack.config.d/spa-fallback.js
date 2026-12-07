// настройка тестового сервера для запуска через градл wasmJsBrowserDevelopmentRun
config.devServer = config.devServer || {};
config.devServer.historyApiFallback = {
    rewrites: [
        { from: /.*/, to: '/index.html' },
    ],
};
