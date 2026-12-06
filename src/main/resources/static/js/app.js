/* 自习室预约服务系统 - 公共脚本 */
(function (global) {
    'use strict';

    /** 统一请求封装，返回后端 Result 的 data，失败时抛出异常 */
    async function api(url, options) {
        const opt = Object.assign({credentials: 'same-origin'}, options || {});
        // 仅把普通对象序列化为 JSON；FormData / URLSearchParams 必须原样交给浏览器，
        // 否则 URLSearchParams 会被 stringify 成 "{}"，后端 @RequestParam 收不到任何参数。
        if (opt.body && opt.body.constructor === Object) {
            opt.headers = Object.assign({'Content-Type': 'application/json'}, opt.headers || {});
            opt.body = JSON.stringify(opt.body);
        }
        const resp = await fetch(url, opt);
        if (resp.status === 401 || resp.status === 403) {
            throw new Error('登录状态失效或权限不足，请重新登录');
        }
        let json;
        try { json = await resp.json(); } catch (e) { throw new Error('服务器返回格式错误'); }
        if (json.code !== 200) throw new Error(json.msg || '操作失败');
        return json.data;
    }

    function post(url, params) {
        const body = params instanceof FormData ? params : new URLSearchParams(params || {});
        return api(url, {method: 'POST', body: body});
    }

    function get(url, params) {
        if (params) {
            const q = new URLSearchParams(params).toString();
            url += (url.includes('?') ? '&' : '?') + q;
        }
        return api(url);
    }

    function notify(message, type) {
        const colors = {
            success: ['#E5F5EF', '#2E7D64'], error: ['#FCE8E8', '#B24C4C'],
            info: ['#E8F1F9', '#2C5F8F'], warn: ['#FFF6D9', '#8A6B12']
        };
        const c = colors[type] || colors.info;
        const box = document.createElement('div');
        box.textContent = message;
        Object.assign(box.style, {
            position: 'fixed', top: '84px', right: '24px', zIndex: 9999,
            background: c[0], color: c[1], padding: '13px 20px', borderRadius: '12px',
            boxShadow: '0 8px 26px rgba(0,0,0,.12)', fontWeight: '600', fontSize: '14px',
            maxWidth: '380px', transition: 'opacity .3s, transform .3s', transform: 'translateY(-10px)'
        });
        document.body.appendChild(box);
        requestAnimationFrame(() => { box.style.opacity = '1'; box.style.transform = 'translateY(0)'; });
        setTimeout(() => { box.style.opacity = '0'; box.style.transform = 'translateY(-10px)'; }, 2800);
        setTimeout(() => box.remove(), 3200);
    }

    function today() {
        const d = new Date();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return d.getFullYear() + '-' + m + '-' + day;
    }

    function escapeHtml(s) {
        return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[c]));
    }

    global.SR = {api, post, get, notify, today, escapeHtml};
})(window);
