package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.entity.Notice;
import com.studyroom.mapper.NoticeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoticeService {

    @Autowired private NoticeMapper noticeMapper;

    public List<Notice> listAll() {
        return noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .orderByDesc(Notice::getTopFlag, Notice::getCreateTime));
    }

    public List<Notice> listTop(int n) {
        return noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .orderByDesc(Notice::getTopFlag, Notice::getCreateTime)
                .last("LIMIT " + n));
    }

    public Notice getById(Long id) {
        Notice n = noticeMapper.selectById(id);
        if (n != null) {
            n.setViewCount((n.getViewCount() == null ? 0 : n.getViewCount()) + 1);
            noticeMapper.updateById(n);
        }
        return n;
    }

    public void add(Notice notice) {
        noticeMapper.insert(notice);
    }

    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
}
