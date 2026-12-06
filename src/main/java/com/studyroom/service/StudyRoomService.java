package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.entity.Seat;
import com.studyroom.entity.StudyRoom;
import com.studyroom.mapper.SeatMapper;
import com.studyroom.mapper.StudyRoomMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StudyRoomService {

    @Autowired private StudyRoomMapper roomMapper;
    @Autowired private SeatMapper seatMapper;

    public List<StudyRoom> listAll() {
        return roomMapper.selectList(new LambdaQueryWrapper<StudyRoom>()
                .orderByDesc(StudyRoom::getRating));
    }

    public List<StudyRoom> listOpen() {
        return roomMapper.selectList(new LambdaQueryWrapper<StudyRoom>()
                .eq(StudyRoom::getStatus, 1)
                .orderByDesc(StudyRoom::getRating));
    }

    public StudyRoom getById(Long id) {
        return roomMapper.selectById(id);
    }

    public List<Seat> seatsOfRoom(Long roomId) {
        return seatMapper.selectList(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getRoomId, roomId)
                .orderByAsc(Seat::getSeatNo));
    }

    public void save(StudyRoom room) {
        if (room.getId() == null) {
            roomMapper.insert(room);
        } else {
            roomMapper.updateById(room);
        }
    }

    public void delete(Long id) {
        roomMapper.deleteById(id);
    }

    public int countSeats(Long roomId) {
        return seatMapper.selectCount(new LambdaQueryWrapper<Seat>().eq(Seat::getRoomId, roomId)).intValue();
    }
}
