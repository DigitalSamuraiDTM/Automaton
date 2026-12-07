'use strict';

// Safari 27.2 передаёт 0 и 1 как NaN через JS tail call в Wasm (WebKit 329421 / CMP-10986).
// try/catch исключает tail position и сохраняет исходное поведение экспортов Skiko.
const TAIL_CALL_WRAPPER =
    /\(\.\.\.([\w$]+)\)\s*=>\s*\(\s*([\w$]+)\s*=\s*([\w$]+)\._(\.[\w$]+|\[(["'])[\w$]+\5\])\s*\)\s*\(\s*\.\.\.\1\s*\)/g;

function rewriteTailCallWrappers(source) {
    let count = 0;
    const code = source.replace(TAIL_CALL_WRAPPER, (match, rest, binding, holder, member) => {
        count++;
        return `(...${rest}) => { try { return (${binding} = ${holder}._${member})(...${rest}) } catch (e) { throw e } }`;
    });
    return { code, count };
}

function findTailCallWrappers(code) {
    return Array.from(code.matchAll(TAIL_CALL_WRAPPER), (match) => match[0]);
}

function skikoNoTailCallLoader(source) {
    const { code, count } = rewriteTailCallWrappers(source);
    if (count === 0) {
        throw new Error(`${this.resourcePath}: Skiko wrapper format changed; Safari workaround was not applied`);
    }
    return code;
}

module.exports = skikoNoTailCallLoader;
module.exports.rewriteTailCallWrappers = rewriteTailCallWrappers;
module.exports.findTailCallWrappers = findTailCallWrappers;
