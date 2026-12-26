(function(command, target, value) {
    try {
        const visible = el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible';
        const text = () => document.body.innerText.slice(0, 12000);
        const key = Symbol.for('quietweb.current');
        if (command === 'snapshot') {
            const refs = new Map();
            window[key] = refs;
            const items = [];
            for (const el of document.querySelectorAll('a[href],button,input,textarea,select,[role="button"]')) {
                if (!visible(el)) continue;
                const ref = 'e' + (refs.size + 1);
                refs.set(ref, el);
                const name = el.getAttribute('aria-label') || el.innerText || el.placeholder || el.name || '';
                items.push({ref, role: el.getAttribute('role') || el.localName, name: name.trim().slice(0,100)});
                if (items.length === 150) break;
            }
            return {title:document.title, url:location.href, items, text:text()};
        }
        if (command === 'text') return {text:text()};
        const el = /^@?e\d+$/.test(target) ? window[key] && window[key].get(target.replace('@','')) : document.querySelector(target);
        if (command === 'wait') return {ready:!!(el && visible(el))};
        if (!el || !el.isConnected || !visible(el)) throw Error('元素失效或不可见，请重新获取快照');
        if (el.matches(':disabled')) throw Error('控件不可用');
        if (command === 'click') el.click();
        else if (command === 'fill') {
            if (!(el instanceof HTMLTextAreaElement || (el instanceof HTMLInputElement && /^(text|search|url|email|tel|number)$/.test(el.type))) || el.readOnly) throw Error('需要可编辑的文本框');
            const setter = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(el),'value').set;
            setter.call(el,value);
            for (const type of ['input','change']) el.dispatchEvent(new Event(type,{bubbles:true}));
        } else throw Error('未知操作');
        return {ok:true};
    } catch (err) { return {error:String(err)}; }
})
